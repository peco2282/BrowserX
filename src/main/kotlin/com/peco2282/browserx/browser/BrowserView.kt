package com.peco2282.browserx.browser

import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.ui.Messages
import com.intellij.ui.jcef.JBCefApp
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefClient
import com.peco2282.browserx.MessageBundle
import org.cef.browser.CefRequestContext
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.callback.CefBeforeDownloadCallback
import org.cef.callback.CefContextMenuParams
import org.cef.callback.CefDownloadItem
import org.cef.callback.CefDownloadItemCallback
import org.cef.callback.CefMenuModel
import org.cef.handler.CefContextMenuHandlerAdapter
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefDownloadHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestContextHandlerAdapter
import java.awt.BorderLayout
import java.awt.Component
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities

class BrowserView(
  private val isPrivate: Boolean = false
) {
  private val listeners = mutableListOf<BrowserListener>()
  private val completedDownloads = mutableSetOf<Int>()
  val state = BrowserState()
  private var pendingUrl: String? = null
  private var browser: JBCefBrowser? = null
  private var privateClient: JBCefClient? = null
  private var privateContext: CefRequestContext? = null

  private val container = JPanel(BorderLayout())

  val component: Component = container
  val isLoaded: Boolean
    get() = browser != null

  init {
    if (!JBCefApp.isSupported()) {
      container.add(
        JLabel(MessageBundle.message("error.jcef.not.supported")),
        BorderLayout.CENTER
      )
    }
  }

  /**
   * Creates the native JCEF browser only when its tab is selected for the first time.
   */
  fun activate() {
    if (browser != null || !JBCefApp.isSupported()) return

    val newBrowser = createBrowser()
    browser = newBrowser
    registerHandlers(newBrowser)
    container.add(newBrowser.component, BorderLayout.CENTER)
    container.revalidate()
    container.repaint()

    pendingUrl?.also {
      pendingUrl = null
      newBrowser.loadURL(it)
    }
  }

  private fun createBrowser(): JBCefBrowser {
    if (!isPrivate) return JBCefBrowser()

    val client = privateClient ?: JBCefApp.getInstance().createClient().also {
      privateClient = it
    }
    val context = privateContext ?: CefRequestContext.createContext(
      object : CefRequestContextHandlerAdapter() {}
    ).also {
      privateContext = it
    }
    val cefBrowser = client.cefClient.createBrowser("about:blank", false, false, context)
    return JBCefBrowser(cefBrowser, client)
  }

  private fun registerHandlers(jbCefBrowser: JBCefBrowser) {
    jbCefBrowser.jbCefClient.addDisplayHandler(
      object : CefDisplayHandlerAdapter() {
        override fun onAddressChange(
          browser: CefBrowser,
          frame: CefFrame,
          url: String
        ) {
          if (frame.isMain) {
            state.url = url
            fireStateChanged()
          }
        }

        override fun onTitleChange(
          browser: CefBrowser,
          title: String
        ) {
          state.title = title
          fireStateChanged()
        }
      },
      jbCefBrowser.cefBrowser
    )

    jbCefBrowser.jbCefClient.addLoadHandler(
      object : CefLoadHandlerAdapter() {
        override fun onLoadEnd(browser: CefBrowser, frame: CefFrame, httpStatusCode: Int) {
          SwingUtilities.invokeLater {
            this@BrowserView.component.requestFocusInWindow()
          }
        }

        override fun onLoadingStateChange(
          browser: CefBrowser,
          isLoading: Boolean,
          canGoBack: Boolean,
          canGoForward: Boolean
        ) {
          state.isLoading = isLoading
          state.canGoBack = canGoBack
          state.canGoForward = canGoForward

          fireStateChanged()
        }
      },
      jbCefBrowser.cefBrowser
    )

    jbCefBrowser.jbCefClient.addContextMenuHandler(
      object : CefContextMenuHandlerAdapter() {
        private val MENU_ID_OPEN_NEW_TAB = 10001

        override fun onBeforeContextMenu(
          browser: CefBrowser,
          frame: CefFrame,
          params: CefContextMenuParams,
          model: CefMenuModel
        ) {
          model.clear()

          if (params.linkUrl != null && params.linkUrl.isNotEmpty()) {
            model.addItem(MENU_ID_OPEN_NEW_TAB, MessageBundle.message("menu.open.new.tab"))
            model.addSeparator()
          }

          model.addItem(CefMenuModel.MenuId.MENU_ID_BACK, MessageBundle.message("menu.back"))
          model.setEnabled(CefMenuModel.MenuId.MENU_ID_BACK, state.canGoBack)

          model.addItem(CefMenuModel.MenuId.MENU_ID_FORWARD, MessageBundle.message("menu.forward"))
          model.setEnabled(CefMenuModel.MenuId.MENU_ID_FORWARD, state.canGoForward)

          model.addItem(CefMenuModel.MenuId.MENU_ID_RELOAD, MessageBundle.message("menu.reload"))
        }

        override fun onContextMenuCommand(
          browser: CefBrowser,
          frame: CefFrame,
          params: CefContextMenuParams,
          commandId: Int,
          eventFlags: Int
        ): Boolean {
          if (commandId == MENU_ID_OPEN_NEW_TAB) {
            val url = params.linkUrl
            if (url != null) {
              listeners.forEach { it.onOpenNewTab(url) }
              return true
            }
          }
          return false
        }
      },
      jbCefBrowser.cefBrowser
    )

    jbCefBrowser.jbCefClient.addLifeSpanHandler(
      object : CefLifeSpanHandlerAdapter() {
        override fun onBeforePopup(
          browser: CefBrowser,
          frame: CefFrame,
          targetUrl: String,
          targetFrameName: String
        ): Boolean {
          listeners.forEach { it.onOpenNewTab(targetUrl) }
          return true
        }
      },
      jbCefBrowser.cefBrowser
    )

    jbCefBrowser.jbCefClient.addDownloadHandler(
      object : CefDownloadHandlerAdapter() {
        override fun onBeforeDownload(
          browser: CefBrowser,
          downloadItem: CefDownloadItem,
          suggestedName: String,
          callback: CefBeforeDownloadCallback
        ): Boolean {
          val target = createDownloadTarget(suggestedName)
          if (isPotentiallyExecutable(suggestedName)) {
            SwingUtilities.invokeLater {
              val result = Messages.showYesNoDialog(
                MessageBundle.message("download.executable.warning", suggestedName),
                MessageBundle.message("download.executable.title"),
                MessageBundle.message("download.continue"),
                MessageBundle.message("download.cancel"),
                Messages.getWarningIcon()
              )
              if (result == Messages.YES) {
                callback.Continue(target.toString(), false)
              }
            }
          } else {
            callback.Continue(target.toString(), false)
          }
          return true
        }

        override fun onDownloadUpdated(
          browser: CefBrowser,
          downloadItem: CefDownloadItem,
          callback: CefDownloadItemCallback
        ) {
          if (downloadItem.isComplete && completedDownloads.add(downloadItem.id)) {
            notify(
              MessageBundle.message("download.complete.title"),
              downloadItem.fullPath.ifBlank { downloadItem.suggestedFileName },
              NotificationType.INFORMATION
            )
          } else if (downloadItem.isCanceled && completedDownloads.add(downloadItem.id)) {
            notify(
              MessageBundle.message("download.cancelled.title"),
              downloadItem.suggestedFileName,
              NotificationType.WARNING
            )
          }
        }
      },
      jbCefBrowser.cefBrowser
    )
  }

  private fun isPotentiallyExecutable(fileName: String): Boolean {
    val extension = fileName.substringAfterLast('.', "").lowercase()
    return extension in setOf(
      "app", "bat", "bin", "cmd", "com", "dmg", "exe", "jar",
      "msi", "pkg", "ps1", "run", "sh"
    )
  }

  private fun createDownloadTarget(suggestedName: String): Path {
    val configured = BrowserXSettings.getInstance().state.downloadDirectory
    val directory = if (configured.isBlank()) {
      Paths.get(System.getProperty("user.home"), "Downloads")
    } else {
      Paths.get(configured)
    }
    Files.createDirectories(directory)
    val safeName = suggestedName
      .substringAfterLast('/')
      .substringAfterLast('\\')
      .ifBlank { "download" }
    var target = directory.resolve(safeName)
    var suffix = 1
    val base = safeName.substringBeforeLast('.', safeName)
    val extension = safeName.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
    while (Files.exists(target)) {
      target = directory.resolve("$base ($suffix)$extension")
      suffix++
    }
    return target
  }

  private fun notify(title: String, content: String, type: NotificationType) {
    Notifications.Bus.notify(
      Notification(MessageBundle.message("plugin.group"), title, content, type)
    )
  }

  fun addListener(listener: BrowserListener) {
    listeners += listener
  }

  fun removeListener(listener: BrowserListener) {
    listeners -= listener
  }

  private fun fireStateChanged() {
    listeners.forEach {
      it.onStateChanged(state)
    }
  }

  fun load(url: String) {
    state.url = url
    val currentBrowser = browser
    if (currentBrowser == null) {
      pendingUrl = url
    } else {
      currentBrowser.loadURL(url)
    }
  }

  fun reload() = browser?.cefBrowser?.reload()

  fun reloadIgnoringCache() = browser?.cefBrowser?.reloadIgnoreCache()

  fun stop() = browser?.cefBrowser?.stopLoad()

  fun find(text: String, forward: Boolean, findNext: Boolean) {
    if (text.isNotEmpty()) {
      browser?.cefBrowser?.find(text, forward, false, findNext)
    }
  }

  fun stopFinding() = browser?.cefBrowser?.stopFinding(true)

  fun changeZoom(delta: Double) {
    val cefBrowser = browser?.cefBrowser ?: return
    state.zoomLevel = (cefBrowser.zoomLevel + delta).coerceIn(-5.0, 5.0)
    cefBrowser.zoomLevel = state.zoomLevel
    fireStateChanged()
  }

  fun resetZoom() {
    val cefBrowser = browser?.cefBrowser ?: return
    state.zoomLevel = 0.0
    cefBrowser.zoomLevel = 0.0
    fireStateChanged()
  }

  fun openDevTools() {
    activate()
    browser?.cefBrowser?.openDevTools()
  }

  fun back() = browser?.cefBrowser?.goBack()

  fun forward() = browser?.cefBrowser?.goForward()

  fun suspend() {
    val currentBrowser = browser ?: return
    pendingUrl = state.url
    currentBrowser.dispose()
    browser = null
    container.removeAll()
    container.revalidate()
    container.repaint()
  }

  fun dispose() {
    browser?.dispose()
    browser = null
    pendingUrl = null
    container.removeAll()
    privateContext?.dispose()
    privateContext = null
    privateClient?.dispose()
    privateClient = null
    completedDownloads.clear()
    listeners.clear()
  }
}

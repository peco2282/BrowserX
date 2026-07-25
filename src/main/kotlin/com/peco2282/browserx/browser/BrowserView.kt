package com.peco2282.browserx.browser

import com.intellij.ui.jcef.JBCefApp
import com.intellij.ui.jcef.JBCefBrowser
import com.peco2282.browserx.MessageBundle
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.callback.CefContextMenuParams
import org.cef.callback.CefMenuModel
import org.cef.handler.CefContextMenuHandlerAdapter
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import java.awt.Component
import javax.swing.JLabel
import javax.swing.SwingUtilities

class BrowserView {
  private val listeners = mutableListOf<BrowserListener>()
  val state = BrowserState()

  private val browser =
    if (JBCefApp.isSupported()) {
      JBCefBrowser()
    } else
      null

  val component: Component =
    browser?.component
      ?: JLabel(MessageBundle.message("error.jcef.not.supported"))

  init {
    browser?.jbCefClient?.addDisplayHandler(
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
      browser.cefBrowser
    )

    browser?.jbCefClient?.addLoadHandler(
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
      browser.cefBrowser
    )

    browser?.jbCefClient?.addContextMenuHandler(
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
      browser.cefBrowser
    )

    browser?.jbCefClient?.addLifeSpanHandler(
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
      browser.cefBrowser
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

  fun load(url: String) = browser?.loadURL(url)

  fun reload() = browser?.cefBrowser?.reload()

  fun back() = browser?.cefBrowser?.goBack()

  fun forward() = browser?.cefBrowser?.goForward()

  fun dispose() {
    browser?.dispose()
    listeners.clear()
  }
}
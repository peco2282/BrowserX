package com.peco2282.browserx.toolWindow

import com.intellij.icons.AllIcons
import com.intellij.notification.Notification
import com.intellij.notification.Notifications
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.JBPopupMenu
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.components.JBTextField
import com.peco2282.browserx.MessageBundle
import com.peco2282.browserx.browser.*
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.dnd.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.swing.JButton
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.event.ChangeEvent
import javax.swing.event.ChangeListener

class BrowserPanel(
  @Suppress("UNUSED_PARAMETER")
  private val project: Project
) : JPanel(BorderLayout()),
  BrowserManager.Listener,
  BrowserListener {
  companion object {
    val BOX_DIMENSION = Dimension(20, 20)
    private val buttonInitializer: JButton.() -> Unit = {
      preferredSize = BOX_DIMENSION
      border = null
      isContentAreaFilled = false
    }
  }

  private val manager = project.service<BrowserManager>()

  private val tabs = JBTabbedPane()

  private val backButton = JButton(AllIcons.Actions.Back).apply(buttonInitializer)
  private val forwardButton = JButton(AllIcons.Actions.Forward).apply(buttonInitializer)
  private val reloadButton = JButton(AllIcons.Actions.Refresh).apply(buttonInitializer)
  private val homeButton = JButton(AllIcons.Nodes.HomeFolder).apply(buttonInitializer)
  private val starButton = JButton(AllIcons.Nodes.NotFavoriteOnHover).apply(buttonInitializer)
  private val bookmarksButton = JButton(AllIcons.Gutter.Bookmark).apply(buttonInitializer)
  private val historyButton = JButton(AllIcons.General.History).apply(buttonInitializer)
  private val newTabButton = JButton(AllIcons.General.Add).apply(buttonInitializer)

  private val urlField = JBTextField()

  private val goButton = JButton(MessageBundle.message("button.go"))

  init {
    val navigation = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4))

    navigation.add(backButton)
    navigation.add(forwardButton)
    navigation.add(reloadButton)
    navigation.add(homeButton)
    navigation.add(starButton)
    navigation.add(bookmarksButton)
    navigation.add(historyButton)
    navigation.add(newTabButton)

    val toolbar = JPanel(BorderLayout())

    toolbar.add(navigation, BorderLayout.WEST)
    toolbar.add(urlField, BorderLayout.CENTER)
    toolbar.add(goButton, BorderLayout.EAST)

    add(toolbar, BorderLayout.NORTH)
    add(tabs, BorderLayout.CENTER)

    manager.addListener(this)

    registerToolbar()
    registerTabs()

    manager.allTabs.forEach {
      addTab(it)
    }

    manager.currentTab?.let {
      selectTab(it)
    }

    historyButton.isEnabled = manager.getHistories().isNotEmpty()
  }

  private fun registerToolbar() {
    backButton.addActionListener {
      manager.currentTab?.controller?.back()
    }

    forwardButton.addActionListener {
      manager.currentTab?.controller?.forward()
    }

    reloadButton.addActionListener {
      manager.currentTab?.controller?.reload()
    }

    homeButton.addActionListener {
      manager.currentTab?.controller?.home()
    }

    starButton.addActionListener {
      manager.currentTab?.let { tab ->
        val url = tab.url
        val title = tab.title
        if (url.isNotEmpty() && !url.startsWith("about:")) {
          val (titleKey, descKey) = if (manager.getBookmarks().any { it.url == url }) {
            manager.removeBookmark(url)
            MessageBundle.message("bookmarks.remove.success.title") to MessageBundle.message("bookmarks.remove.success.desc", title.ifEmpty { url })
          } else {
            manager.addBookmark(url, title)
            MessageBundle.message("bookmarks.add.success.title") to MessageBundle.message("bookmarks.add.success.desc", title.ifEmpty { url })
          }

          Notifications.Bus.notify(
            Notification(
              MessageBundle.message("plugin.group"),
              titleKey,
              descKey,
              com.intellij.notification.NotificationType.INFORMATION
            )
          )
        }
      }
    }

    bookmarksButton.addActionListener {
      val popup = JBPopupMenu()
      val bookmarks = manager.getBookmarks()
      if (bookmarks.isEmpty()) {
        popup.add(JMenuItem(MessageBundle.message("bookmarks.empty"))).isEnabled = false
      } else {
        bookmarks.forEach { bookmark ->
          val item = JMenuItem(bookmark.title)
          item.addActionListener {
            manager.currentTab?.controller?.open(bookmark.url)
          }
          item.toolTipText = bookmark.url
          popup.add(item)
        }
      }
      popup.show(bookmarksButton, 0, bookmarksButton.height)
    }

    historyButton.addActionListener {
      val popup = JBPopupMenu()
      val histories = manager.getHistories().take(20)
      if (histories.isEmpty()) {
        popup.add(JMenuItem(MessageBundle.message("history.empty"))).isEnabled = false
      } else {
        val formatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        histories.forEach { history ->
          val time = formatter.format(Instant.ofEpochMilli(history.timestamp))
          val item = JMenuItem("[$time] ${history.title}")
          item.addActionListener {
            manager.currentTab?.controller?.open(history.url)
          }
          item.toolTipText = history.url
          popup.add(item)
        }
      }
      popup.show(historyButton, 0, historyButton.height)
    }

    goButton.addActionListener {
      val url = urlField.text.trim()
      if (url.isNotEmpty()) {
        manager.currentTab?.controller?.open(url)
        urlField.transferFocus()
      }
    }

    urlField.addActionListener {
      val url = urlField.text.trim()
      if (url.isNotEmpty()) {
        manager.currentTab?.controller?.open(url)
        urlField.transferFocus()
      }
    }

    newTabButton.addActionListener {
      manager.newTab()
    }
  }

  private fun registerTabs() {
    tabs.addChangeListener(object : ChangeListener {
      override fun stateChanged(e: ChangeEvent?) {
        val index = tabs.selectedIndex
        if (index < 0)
          return
        val tab = try {
          manager[index]
        } catch (_: Exception) {
          null
        }
        if (tab != null && manager.currentTab != tab) {
          manager.select(tab)
        }
      }
    })

    setupTabDnD()
  }

  private fun setupTabDnD() {
    val dragSource = DragSource.getDefaultDragSource()
    val dragGestureListener = DragGestureListener { dge ->
      val index = tabs.ui.tabForCoordinate(tabs, dge.dragOrigin.x, dge.dragOrigin.y)
      if (index != -1) {
        val transferable = object : Transferable {
          override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.stringFlavor)
          override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.stringFlavor
          override fun getTransferData(flavor: DataFlavor): Any = index.toString()
        }
        dge.startDrag(DragSource.DefaultMoveDrop, transferable, object : DragSourceAdapter() {})
      }
    }
    dragSource.createDefaultDragGestureRecognizer(tabs, DnDConstants.ACTION_MOVE, dragGestureListener)

    val dropTargetListener = object : DropTargetAdapter() {
      override fun drop(dtde: DropTargetDropEvent) {
        try {
          if (dtde.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            dtde.acceptDrop(DnDConstants.ACTION_MOVE)
            val fromIndex = dtde.transferable.getTransferData(DataFlavor.stringFlavor).toString().toInt()
            val toIndex = tabs.ui.tabForCoordinate(tabs, dtde.location.x, dtde.location.y)

            if (toIndex != -1 && fromIndex != toIndex) {
              manager.moveTab(fromIndex, toIndex)

              // Instead of rebuilding tabs to reflect UI updates,
              // replace the contents of the existing JBTabbedPane
              val tabTitle = tabs.getTitleAt(fromIndex)
              val tabComponent = tabs.getComponentAt(fromIndex)
              val tabTip = tabs.getToolTipTextAt(fromIndex)
              val tabHeader = tabs.getTabComponentAt(fromIndex)

              tabs.remove(fromIndex)
              tabs.insertTab(tabTitle, null, tabComponent, tabTip, toIndex)
              tabs.setTabComponentAt(toIndex, tabHeader)
              tabs.selectedIndex = toIndex
            }
            dtde.dropComplete(true)
          } else {
            dtde.rejectDrop()
          }
        } catch (_: Exception) {
          dtde.rejectDrop()
        }
      }
    }
    DropTarget(tabs, dropTargetListener)
  }

  private fun addTab(tab: BrowserTab) {
    tab.controller.addListener(this)
    tabs.addTab(
      tab.title,
      tab.component
    )

    val index = tabs.tabCount - 1
    val closeButton = JButton("x").apply {
      border = null
      isContentAreaFilled = false
      addActionListener {
        manager.close(tab)
      }
    }

    val tabComponent = JPanel(FlowLayout(FlowLayout.LEFT, 5, 0)).apply {
      isOpaque = false
      add(javax.swing.JLabel(tab.title))
      add(closeButton)
    }

    tabs.setTabComponentAt(index, tabComponent)
  }

  private fun removeTab(tab: BrowserTab) {
    val index = (0 until tabs.tabCount).firstOrNull {
      tabs.getComponentAt(it) == tab.component
    } ?: -1

    if (index >= 0) {
      tabs.remove(index)
    }

    tab.controller.removeListener(this)
  }

  private fun selectTab(tab: BrowserTab) {
    val index = manager.indexOf(tab)
    if (index < 0)
      return

    tabs.selectedIndex = index
    updateState(tab.state)
  }

  override fun onCurrentTabChanged(tab: BrowserTab?) {
    if (tab == null) {
      urlField.text = ""
      backButton.isEnabled = false
      forwardButton.isEnabled = false
      reloadButton.isEnabled = false
      homeButton.isEnabled = false
      starButton.isEnabled = false
      historyButton.isEnabled = false
      goButton.isEnabled = false
      return
    }

    SwingUtilities.invokeLater {
      selectTab(tab)
      updateState(tab.state)
    }
  }

  override fun onTabAdded(tab: BrowserTab) {
    SwingUtilities.invokeLater {
      addTab(tab)
      selectTab(tab)
    }
  }

  override fun onTabRemoved(tab: BrowserTab) {
    SwingUtilities.invokeLater {
      removeTab(tab)
      manager.currentTab?.let {
        selectTab(it)
      }
    }
  }

  override fun onTabTitleChanged(tab: BrowserTab) {
    SwingUtilities.invokeLater {
      val index = manager.indexOf(tab)
      if (index >= 0) {
        tabs.setTitleAt(
          index,
          tab.title
        )
        val tabComponent = tabs.getTabComponentAt(index) as? JPanel
        val label = tabComponent?.getComponent(0) as? javax.swing.JLabel
        label?.text = tab.title
      }
    }
  }

  override fun onBookmarksChanged() {
    // Bookmark menu is generated dynamically, so no UI update is needed
    SwingUtilities.invokeLater {
      updateToolbar()
    }
  }

  override fun onHistoriesChanged() {
    // History menu is generated dynamically, so no UI update is needed (only history button enablement)
    SwingUtilities.invokeLater {
      historyButton.isEnabled = manager.getHistories().isNotEmpty()
    }
  }

  override fun onStateChanged(state: BrowserState) {
    SwingUtilities.invokeLater {
      manager.currentTab?.let { current ->
        if (current.state === state) {
          updateState(state)
        }
      }
      val index = manager.allTabs.indexOfFirst { it.state === state }
      if (index >= 0 && index < tabs.tabCount) {
        tabs.setTitleAt(index, state.title)
        val tabComponent = tabs.getTabComponentAt(index) as? JPanel
        val label = tabComponent?.getComponent(0) as? javax.swing.JLabel
        label?.text = state.title
      }
    }
  }

  override fun onOpenNewTab(url: String) {
    SwingUtilities.invokeLater {
      openNewTab(url)
    }
  }

  private fun updateState(
    state: BrowserState
  ) {
    SwingUtilities.invokeLater {
      if (!urlField.hasFocus() && urlField.text != state.url) {
        urlField.text = state.url
      }
      backButton.isEnabled =
        state.canGoBack
      forwardButton.isEnabled =
        state.canGoForward
      reloadButton.isEnabled = true
      homeButton.isEnabled = true
      starButton.isEnabled = true
      historyButton.isEnabled = manager.getHistories().isNotEmpty()
      goButton.isEnabled = true

      reloadButton.icon =
        if (state.isLoading)
          AllIcons.Actions.Suspend
        else
          AllIcons.Actions.Refresh

      val isBookmarked = manager.getBookmarks().any { it.url == state.url }
      starButton.icon = if (isBookmarked) AllIcons.Nodes.Favorite else AllIcons.Nodes.NotFavoriteOnHover
    }
  }

  private fun closeCurrentTab() {
    val current = manager.currentTab ?: return
    manager.close(current)
  }

  private fun openNewTab(url: String = BrowserController.HOME_URL) = manager.newTab(url)

  private fun reloadCurrentTab() = manager.currentTab?.controller?.reload()

  private fun goBack() = manager.currentTab?.controller?.back()

  private fun goForward() = manager.currentTab?.controller?.forward()

  private fun goHome() = manager.currentTab?.controller?.home()

  private fun openCurrentUrl() {
    val url = urlField.text.trim()
    if (url.isNotEmpty()) {
      manager.currentTab?.controller?.open(url)
    }
  }

  private fun updateToolbar() {
    val state = manager.currentTab?.state
    if (state == null) {
      urlField.text = ""
      backButton.isEnabled = false
      forwardButton.isEnabled = false
      reloadButton.isEnabled = false
      homeButton.isEnabled = false
      goButton.isEnabled = false
      return
    }

    updateState(state)
  }

  private fun updateTabTitles() {
    manager.allTabs.forEachIndexed { index, tab ->
      if (index < tabs.tabCount) {
        tabs.setTitleAt(
          index,
          tab.state.title
        )
        val tabComponent = tabs.getTabComponentAt(index) as? JPanel
        val label = tabComponent?.getComponent(0) as? javax.swing.JLabel
        label?.text = tab.state.title

      }
    }
  }

  private fun updateSelectedTab() {
    val current = manager.currentTab ?: return
    val index = manager.indexOf(current)
    if (index >= 0 && tabs.selectedIndex != index) {
      tabs.selectedIndex = index
    }
  }

  fun dispose() = manager.dispose()
}

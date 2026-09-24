package com.peco2282.browserx.toolWindow

import com.intellij.icons.AllIcons
import com.intellij.notification.Notification
import com.intellij.notification.Notifications
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CustomShortcutSet
import com.intellij.openapi.components.service
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.JBPopupMenu
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.components.JBTextField
import com.peco2282.browserx.MessageBundle
import com.peco2282.browserx.browser.*
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.dnd.*
import java.awt.event.InputEvent
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.KeyStroke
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
  private val devToolsButton = JButton(AllIcons.Actions.StartDebugger).apply(buttonInitializer)
  private val moreButton = JButton("⋮").apply(buttonInitializer)
  private val securityLabel = JLabel()

  private val urlField = JBTextField()

  private val goButton = JButton(MessageBundle.message("button.go"))
  private val findField = JBTextField()
  private val findPanel = JPanel(BorderLayout(4, 0))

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
    navigation.add(devToolsButton)
    navigation.add(moreButton)

    val toolbar = JPanel(BorderLayout())

    toolbar.add(navigation, BorderLayout.WEST)
    val addressPanel = JPanel(BorderLayout(4, 0))
    addressPanel.add(securityLabel, BorderLayout.WEST)
    addressPanel.add(urlField, BorderLayout.CENTER)
    toolbar.add(addressPanel, BorderLayout.CENTER)
    toolbar.add(goButton, BorderLayout.EAST)

    val topPanel = JPanel(BorderLayout())
    topPanel.add(toolbar, BorderLayout.NORTH)
    configureFindPanel()
    topPanel.add(findPanel, BorderLayout.SOUTH)
    add(topPanel, BorderLayout.NORTH)
    add(tabs, BorderLayout.CENTER)

    manager.addListener(this)

    registerToolbar()
    registerTabs()
    registerShortcuts()

    manager.allTabs.forEach {
      addTab(it)
    }

    manager.currentTab?.let {
      selectTab(it)
    }

    historyButton.isEnabled = manager.getHistories().isNotEmpty()
  }

  private fun registerShortcuts() {
    val menuMask = Toolkit.getDefaultToolkit().menuShortcutKeyMaskEx

    registerShortcut(KeyStroke.getKeyStroke('L'.code, menuMask)) {
      urlField.requestFocusInWindow()
      urlField.selectAll()
    }
    registerShortcut(KeyStroke.getKeyStroke('T'.code, menuMask)) {
      openNewTab()
    }
    registerShortcut(KeyStroke.getKeyStroke('W'.code, menuMask)) {
      closeCurrentTab()
    }
    registerShortcut(KeyStroke.getKeyStroke('R'.code, menuMask)) {
      reloadOrStopCurrentTab()
    }
    registerShortcut(KeyStroke.getKeyStroke('F'.code, menuMask)) {
      showFindBar()
    }
    registerShortcut(KeyStroke.getKeyStroke('+'.code, menuMask)) {
      manager.currentTab?.controller?.zoomIn()
    }
    registerShortcut(KeyStroke.getKeyStroke('='.code, menuMask)) {
      manager.currentTab?.controller?.zoomIn()
    }
    registerShortcut(KeyStroke.getKeyStroke('-'.code, menuMask)) {
      manager.currentTab?.controller?.zoomOut()
    }
    registerShortcut(KeyStroke.getKeyStroke('0'.code, menuMask)) {
      manager.currentTab?.controller?.resetZoom()
    }
    val devToolsMask = if (com.intellij.openapi.util.SystemInfo.isMac) {
      menuMask or InputEvent.ALT_DOWN_MASK
    } else {
      menuMask or InputEvent.SHIFT_DOWN_MASK
    }
    registerShortcut(KeyStroke.getKeyStroke('I'.code, devToolsMask)) {
      manager.currentTab?.controller?.openDevTools()
    }
    registerShortcut(KeyStroke.getKeyStroke("alt LEFT")) {
      goBack()
    }
    registerShortcut(KeyStroke.getKeyStroke("alt RIGHT")) {
      goForward()
    }
    registerShortcut(KeyStroke.getKeyStroke("ctrl TAB")) {
      selectRelativeTab(1)
    }
    registerShortcut(KeyStroke.getKeyStroke("ctrl shift TAB")) {
      selectRelativeTab(-1)
    }
    registerShortcut(KeyStroke.getKeyStroke("ESCAPE")) {
      if (findPanel.isVisible) hideFindBar()
    }
  }

  private fun registerShortcut(keyStroke: KeyStroke, action: () -> Unit) {
    object : DumbAwareAction() {
      override fun actionPerformed(event: AnActionEvent) {
        action()
      }
    }.registerCustomShortcutSet(CustomShortcutSet(keyStroke), this)
  }

  private fun selectRelativeTab(offset: Int) {
    if (manager.size < 2) return
    val current = manager.currentTab ?: return
    val currentIndex = manager.indexOf(current)
    val targetIndex = (currentIndex + offset + manager.size) % manager.size
    manager.select(targetIndex)
  }

  private fun registerToolbar() {
    backButton.addActionListener {
      manager.currentTab?.controller?.back()
    }

    forwardButton.addActionListener {
      manager.currentTab?.controller?.forward()
    }

    reloadButton.addActionListener {
      reloadOrStopCurrentTab()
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
        popup.addSeparator()
        popup.add(JMenuItem(MessageBundle.message("history.clear")).apply {
          addActionListener { manager.clearHistory() }
        })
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

    devToolsButton.toolTipText = MessageBundle.message("devtools.open")
    devToolsButton.addActionListener {
      manager.currentTab?.controller?.openDevTools()
    }

    moreButton.addActionListener {
      showMoreMenu()
    }
  }

  private fun configureFindPanel() {
    val controls = JPanel(FlowLayout(FlowLayout.RIGHT, 2, 2))
    val previous = JButton("↑").apply(buttonInitializer)
    val next = JButton("↓").apply(buttonInitializer)
    val close = JButton("×").apply(buttonInitializer)
    findPanel.add(JLabel(MessageBundle.message("find.label")), BorderLayout.WEST)
    findPanel.add(findField, BorderLayout.CENTER)
    controls.add(previous)
    controls.add(next)
    controls.add(close)
    findPanel.add(controls, BorderLayout.EAST)
    findPanel.isVisible = false

    findField.document.addDocumentListener(object : javax.swing.event.DocumentListener {
      override fun insertUpdate(event: javax.swing.event.DocumentEvent) = find(false)
      override fun removeUpdate(event: javax.swing.event.DocumentEvent) = find(false)
      override fun changedUpdate(event: javax.swing.event.DocumentEvent) = find(false)
    })
    findField.addActionListener { find(true) }
    previous.addActionListener { find(true, false) }
    next.addActionListener { find(true, true) }
    close.addActionListener { hideFindBar() }
  }

  private fun find(findNext: Boolean, forward: Boolean = true) {
    manager.currentTab?.controller?.find(findField.text, forward, findNext)
  }

  private fun showFindBar() {
    findPanel.isVisible = true
    findField.requestFocusInWindow()
    findField.selectAll()
    revalidate()
  }

  private fun hideFindBar() {
    manager.currentTab?.controller?.stopFinding()
    findPanel.isVisible = false
    revalidate()
  }

  private fun showMoreMenu() {
    val popup = JBPopupMenu()
    popup.add(JMenuItem(MessageBundle.message("menu.private.tab")).apply {
      addActionListener { manager.newTab(isPrivate = true) }
    })
    popup.add(JMenuItem(MessageBundle.message("menu.find")).apply {
      addActionListener { showFindBar() }
    })
    popup.add(JMenuItem(MessageBundle.message("devtools.open")).apply {
      addActionListener { manager.currentTab?.controller?.openDevTools() }
    })
    popup.addSeparator()
    popup.add(JMenuItem(MessageBundle.message("menu.zoom.in")).apply {
      addActionListener { manager.currentTab?.controller?.zoomIn() }
    })
    popup.add(JMenuItem(MessageBundle.message("menu.zoom.out")).apply {
      addActionListener { manager.currentTab?.controller?.zoomOut() }
    })
    popup.add(JMenuItem(MessageBundle.message("menu.zoom.reset")).apply {
      addActionListener { manager.currentTab?.controller?.resetZoom() }
    })
    popup.addSeparator()
    popup.add(JMenuItem(MessageBundle.message("menu.reload.no.cache")).apply {
      addActionListener { manager.currentTab?.controller?.reloadIgnoringCache() }
    })
    popup.add(JMenuItem(MessageBundle.message("menu.clear.data")).apply {
      addActionListener { clearBrowsingData() }
    })
    popup.add(JMenuItem(MessageBundle.message("menu.settings")).apply {
      addActionListener {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, BrowserXConfigurable::class.java)
      }
    })
    popup.show(moreButton, 0, moreButton.height)
  }

  private fun clearBrowsingData() {
    manager.clearHistory()
    BrowserPrivacy.clearCookiesAndConnections {
      SwingUtilities.invokeLater {
        manager.currentTab?.controller?.reloadIgnoringCache()
        Notifications.Bus.notify(
          Notification(
            MessageBundle.message("plugin.group"),
            MessageBundle.message("privacy.cleared.title"),
            MessageBundle.message("privacy.cleared.desc"),
            com.intellij.notification.NotificationType.INFORMATION
          )
        )
      }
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
      add(javax.swing.JLabel(displayTitle(tab)))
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
      devToolsButton.isEnabled = false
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
        label?.text = displayTitle(tab)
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
        val tab = manager.allTabs[index]
        label?.text = displayTitle(tab)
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
      devToolsButton.isEnabled = true
      historyButton.isEnabled = manager.getHistories().isNotEmpty()
      goButton.isEnabled = true

      reloadButton.icon =
        if (state.isLoading)
          AllIcons.Actions.Suspend
        else
          AllIcons.Actions.Refresh

      val isHttp = state.url.startsWith("http://", ignoreCase = true)
      securityLabel.text = if (isHttp) "⚠" else if (state.url.startsWith("https://")) "🔒" else ""
      securityLabel.foreground = if (isHttp) Color(0xC7, 0x54, 0x50) else Color(0x4F, 0x8A, 0x5B)
      securityLabel.toolTipText = when {
        isHttp -> MessageBundle.message("security.insecure")
        state.url.startsWith("https://") -> MessageBundle.message("security.secure")
        else -> null
      }

      val isBookmarked = manager.getBookmarks().any { it.url == state.url }
      starButton.icon = if (isBookmarked) AllIcons.Nodes.Favorite else AllIcons.Nodes.NotFavoriteOnHover
    }
  }

  private fun closeCurrentTab() {
    val current = manager.currentTab ?: return
    manager.close(current)
  }

  private fun openNewTab(url: String = BrowserController.HOME_URL) = manager.newTab(url)

  private fun reloadOrStopCurrentTab() {
    manager.currentTab?.let {
      if (it.state.isLoading) it.controller.stop() else it.controller.reload()
    }
  }

  private fun goBack() = manager.currentTab?.controller?.back()

  private fun goForward() = manager.currentTab?.controller?.forward()

  private fun goHome() = manager.currentTab?.controller?.home()

  private fun openCurrentUrl() {
    val url = urlField.text.trim()
    if (url.isNotEmpty()) {
      manager.currentTab?.controller?.open(url)
    }
  }

  private fun displayTitle(tab: BrowserTab): String =
    if (tab.isPrivate) "◉ ${tab.title}" else tab.title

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
        label?.text = displayTitle(tab)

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

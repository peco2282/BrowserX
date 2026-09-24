package com.peco2282.browserx.browser

import com.intellij.openapi.components.Service
import java.util.*

@Service(Service.Level.PROJECT)
class BrowserManager {
  interface Listener {
    fun onCurrentTabChanged(tab: BrowserTab?) {}

    fun onTabAdded(tab: BrowserTab) {}

    fun onTabRemoved(tab: BrowserTab) {}

    fun onTabTitleChanged(tab: BrowserTab) {}

    fun onBookmarksChanged() {}
    fun onHistoriesChanged() {}
  }

  private val listeners = mutableListOf<Listener>()
  private val tabs = mutableListOf<BrowserTab>()

  var currentTab: BrowserTab? = null
    private set

  val allTabs: List<BrowserTab>
    get() = Collections.unmodifiableList(tabs)

  val size: Int
    get() = tabs.size

  init {
    val settings = BrowserXSettings.getInstance()
    val state = settings.state
    if (!state.restoreTabs || state.tabs.isEmpty()) {
      newTab()
    } else {
      state.tabs.forEach { tabState ->
        newTab(tabState.url, false).apply {
          title = tabState.title
        }
      }
      val selectedIndex = state.selectedIndex.coerceIn(0, tabs.size - 1)
      select(selectedIndex)
    }
  }

  fun addHistory(url: String, title: String) {
    if (url.startsWith("about:")) return
    val settings = BrowserXSettings.getInstance()
    if (!settings.state.historyEnabled) return

    if (settings.state.histories.firstOrNull()?.url == url) return

    val history = HistoryState(url, title, System.currentTimeMillis())
    settings.state.histories.add(0, history)
    val limit = settings.state.historyLimit.coerceIn(0, 10_000)
    while (settings.state.histories.size > limit) {
      settings.state.histories.removeAt(settings.state.histories.size - 1)
    }
    listeners.forEach { it.onHistoriesChanged() }
  }

  fun addBookmark(url: String, title: String) {
    val settings = BrowserXSettings.getInstance()
    if (settings.state.bookmarks.none { it.url == url }) {
      settings.state.bookmarks.add(BookmarkState(url, title))
      listeners.forEach { it.onBookmarksChanged() }
    }
  }

  fun removeBookmark(url: String) {
    val settings = BrowserXSettings.getInstance()
    if (settings.state.bookmarks.removeIf { it.url == url }) {
      listeners.forEach { it.onBookmarksChanged() }
    }
  }

  fun getBookmarks(): List<BookmarkState> = BrowserXSettings.getInstance().state.bookmarks

  fun getHistories(): List<HistoryState> = BrowserXSettings.getInstance().state.histories

  fun clearHistory() {
    BrowserXSettings.getInstance().state.histories.clear()
    listeners.forEach { it.onHistoriesChanged() }
  }

  fun saveState() {
    val settings = BrowserXSettings.getInstance()
    if (!settings.state.restoreTabs) {
      settings.state.tabs.clear()
      settings.state.selectedIndex = 0
      return
    }
    val persistentTabs = tabs.filterNot { it.isPrivate }
    settings.state.tabs = persistentTabs.map { TabState(it.url, it.title) }.toMutableList()
    settings.state.selectedIndex = persistentTabs.indexOf(currentTab).coerceAtLeast(0)
  }

  fun addListener(listener: Listener) {
    listeners += listener
  }

  fun removeListener(listener: Listener) {
    listeners -= listener
  }


  fun newTab(
    url: String = BrowserXSettings.getInstance().state.homeUrl.ifBlank { BrowserController.HOME_URL },
    select: Boolean = true,
    isPrivate: Boolean = false
  ): BrowserTab {
    val tab = BrowserTab(isPrivate)
    tab.controller.addListener(object : BrowserListener {
      override fun onStateChanged(state: BrowserState) {
        if (!tab.isPrivate && !state.isLoading && state.url.isNotEmpty()) {
          addHistory(state.url, state.title)
        }
        listeners.forEach { listener ->
          listener.onTabTitleChanged(tab)
        }
        saveState()
      }

      override fun onOpenNewTab(url: String) {
        newTab(url, isPrivate = tab.isPrivate)
      }
    })
    tabs += tab
    if (select) {
      currentTab = tab
      tab.activate()
    }
    tab.controller.open(url)
    if (select) {
      enforceLoadedTabLimit()
    }
    listeners.forEach {
      it.onTabAdded(tab)
    }

    if (select) {
      listeners.forEach {
        it.onCurrentTabChanged(tab)
      }
    }
    saveState()
    return tab
  }

  fun select(tab: BrowserTab) {
    if (!tabs.contains(tab))
      return
    if (currentTab == tab)
      return

    currentTab = tab
    tab.activate()
    enforceLoadedTabLimit()
    listeners.forEach {
      it.onCurrentTabChanged(tab)
    }
    saveState()
  }

  fun select(index: Int) {
    if (index !in tabs.indices)
      return

    select(tabs[index])
  }

  fun close(tab: BrowserTab) {
    val removedIndex = tabs.indexOf(tab)
    if (!tabs.remove(tab))
      return

    tab.dispose()
    listeners.forEach {
      it.onTabRemoved(tab)
    }

    when {
      tabs.isEmpty() -> {
        newTab()
      }

      currentTab == tab -> {
        currentTab = tabs[removedIndex.coerceAtMost(tabs.lastIndex)]
        currentTab?.activate()
        enforceLoadedTabLimit()
        listeners.forEach {
          it.onCurrentTabChanged(currentTab)
        }
      }
    }
    saveState()
  }

  fun closeAll() {
    tabs.forEach {
      it.dispose()
    }
    tabs.clear()
    currentTab = null
    listeners.forEach {
      it.onCurrentTabChanged(null)
    }
    saveState()
  }

  fun indexOf(tab: BrowserTab): Int = tabs.indexOf(tab)

  fun moveTab(fromIndex: Int, toIndex: Int) {
    if (fromIndex !in tabs.indices || toIndex !in tabs.indices || fromIndex == toIndex)
      return

    val tab = tabs.removeAt(fromIndex)
    tabs.add(toIndex, tab)
    saveState()
  }

  operator fun get(index: Int): BrowserTab = tabs[index]

  private fun enforceLoadedTabLimit() {
    val limit = BrowserXSettings.getInstance().state.maxLoadedTabs.coerceAtLeast(1)
    val loadedBackgroundTabs = tabs
      .filter { it !== currentTab && it.isLoaded }
      .sortedBy { it.lastActivatedAt }
    val excess = (tabs.count { it.isLoaded } - limit).coerceAtLeast(0)
    loadedBackgroundTabs.take(excess).forEach { it.suspend() }
  }

  fun dispose() {
    saveState()
    tabs.forEach { it.dispose() }
    tabs.clear()
    currentTab = null
    listeners.clear()
  }
}

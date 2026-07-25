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
    if (state.tabs.isEmpty()) {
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

    if (settings.state.histories.firstOrNull()?.url == url) return

    val history = HistoryState(url, title, System.currentTimeMillis())
    settings.state.histories.add(0, history)
    // Max 1000
    if (settings.state.histories.size > 1000) {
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

  fun saveState() {
    val settings = BrowserXSettings.getInstance()
    settings.state.tabs = tabs.map { TabState(it.url, it.title) }.toMutableList()
    settings.state.selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
  }

  fun addListener(listener: Listener) {
    listeners += listener
  }

  fun removeListener(listener: Listener) {
    listeners -= listener
  }


  fun newTab(
    url: String = BrowserController.HOME_URL,
    select: Boolean = true
  ): BrowserTab {
    val tab = BrowserTab()
    tab.controller.addListener(object : BrowserListener {
      override fun onStateChanged(state: BrowserState) {
        if (!state.isLoading && state.url.isNotEmpty()) {
          addHistory(state.url, state.title)
        }
        listeners.forEach { listener ->
          listener.onTabTitleChanged(tab)
        }
        saveState()
      }

      override fun onOpenNewTab(url: String) {
        newTab(url)
      }
    })
    tabs += tab
    if (select) {
      currentTab = tab
    }
    tab.controller.open(url)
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
    if (!tabs.remove(tab))
      return

    tab.dispose()
    listeners.forEach {
      it.onTabRemoved(tab)
    }

    when {
      tabs.isEmpty() -> {
        currentTab = null
        listeners.forEach {
          it.onCurrentTabChanged(null)
        }
      }

      currentTab == tab -> {
        currentTab = tabs.last()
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

  fun dispose() {
    closeAll()
    listeners.clear()
  }
}
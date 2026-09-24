package com.peco2282.browserx.browser

import com.intellij.openapi.components.*

data class TabState(
  var url: String = BrowserController.HOME_URL,
  var title: String = BrowserController.NEW_TAB
)

data class BookmarkState(
  var url: String = "",
  var title: String = ""
)

data class HistoryState(
  var url: String = "",
  var title: String = "",
  var timestamp: Long = 0
)

data class BrowserXState(
  var tabs: MutableList<TabState> = mutableListOf(),
  var selectedIndex: Int = 0,
  var bookmarks: MutableList<BookmarkState> = mutableListOf(),
  var histories: MutableList<HistoryState> = mutableListOf(),
  var homeUrl: String = BrowserController.HOME_URL,
  var searchUrl: String = "https://www.google.com/search?q={query}",
  var restoreTabs: Boolean = true,
  var historyEnabled: Boolean = true,
  var historyLimit: Int = 1000,
  var downloadDirectory: String = "",
  var maxLoadedTabs: Int = 8
)

@Service(Service.Level.APP)
@State(
  name = "com.peco2282.browserx.browser.BrowserXSettings",
  storages = [Storage("browserx.xml")]
)
class BrowserXSettings : PersistentStateComponent<BrowserXState> {
  private var myState = BrowserXState()

  override fun getState(): BrowserXState = myState

  override fun loadState(state: BrowserXState) {
    myState = state
  }

  companion object {
    fun getInstance(): BrowserXSettings = service()
  }
}

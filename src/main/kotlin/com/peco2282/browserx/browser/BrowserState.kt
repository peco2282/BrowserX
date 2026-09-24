package com.peco2282.browserx.browser

data class BrowserState(
  var url: String = BrowserController.HOME_URL,
  var title: String = BrowserController.NEW_TAB,
  var isLoading: Boolean = false,
  var canGoBack: Boolean = false,
  var canGoForward: Boolean = false,
  var zoomLevel: Double = 0.0
)

package com.peco2282.browserx.browser

interface BrowserListener {
  fun onStateChanged(state: BrowserState) {}
  fun onOpenNewTab(url: String) {}
}
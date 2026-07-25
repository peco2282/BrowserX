package com.peco2282.browserx.browser

import com.peco2282.browserx.MessageBundle

class BrowserController(
  private val view: BrowserView
) {
  companion object {
    const val HOME_URL = "https://google.com"
    val NEW_TAB = MessageBundle.message("menu.newtab")
  }

  fun open(url: String) {
    val trimmedUrl = url.trim()

    @Suppress("HttpUrlsUsage")
    val target = when {
      trimmedUrl.startsWith("http://", ignoreCase = true) ||
          trimmedUrl.startsWith("https://", ignoreCase = true) ||
          trimmedUrl.startsWith("file://", ignoreCase = true) ||
          trimmedUrl.startsWith("about:", ignoreCase = true) -> trimmedUrl

      trimmedUrl.contains("://") -> trimmedUrl
      trimmedUrl.contains(".") && !trimmedUrl.contains(" ") -> "https://$trimmedUrl"
      else -> "https://www.google.com/search?q=${trimmedUrl.replace(" ", "+")}"
    }

    view.load(target)
  }

  fun home() = open(HOME_URL)

  fun reload() = view.reload()

  fun back() {
    if (view.state.canGoBack) {
      view.back()
    }
  }

  fun forward() {
    if (view.state.canGoForward) {
      view.forward()
    }
  }

  val state: BrowserState
    get() = view.state

  fun addListener(listener: BrowserListener) = view.addListener(listener)

  fun removeListener(listener: BrowserListener) = view.removeListener(listener)

  fun dispose() = view.dispose()
}

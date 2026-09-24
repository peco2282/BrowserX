package com.peco2282.browserx.browser

import com.peco2282.browserx.MessageBundle
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class BrowserController(
  private val view: BrowserView
) {
  companion object {
    const val HOME_URL = "https://google.com"
    val NEW_TAB = MessageBundle.message("menu.newtab")
  }

  fun open(url: String) {
    val trimmedUrl = url.trim()
    if (trimmedUrl.isEmpty()) return

    @Suppress("HttpUrlsUsage")
    val target = when {
      trimmedUrl.startsWith("http://", ignoreCase = true) ||
          trimmedUrl.startsWith("https://", ignoreCase = true) ||
          trimmedUrl.startsWith("file://", ignoreCase = true) ||
          trimmedUrl.startsWith("about:", ignoreCase = true) -> trimmedUrl

      trimmedUrl.contains("://") -> trimmedUrl
      trimmedUrl.contains(".") && !trimmedUrl.contains(" ") -> "https://$trimmedUrl"
      else -> {
        val encoded = URLEncoder.encode(trimmedUrl, StandardCharsets.UTF_8)
        BrowserXSettings.getInstance().state.searchUrl
          .takeIf { it.contains("{query}") }
          ?.replace("{query}", encoded)
          ?: "https://www.google.com/search?q=$encoded"
      }
    }

    view.load(target)
  }

  fun home() = open(BrowserXSettings.getInstance().state.homeUrl.ifBlank { HOME_URL })

  fun reload() = view.reload()

  fun reloadIgnoringCache() = view.reloadIgnoringCache()

  fun stop() = view.stop()

  fun find(text: String, forward: Boolean = true, findNext: Boolean = false) =
    view.find(text, forward, findNext)

  fun stopFinding() = view.stopFinding()

  fun zoomIn() = view.changeZoom(0.5)

  fun zoomOut() = view.changeZoom(-0.5)

  fun resetZoom() = view.resetZoom()

  fun openDevTools() = view.openDevTools()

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

package com.peco2282.browserx.browser

import java.awt.Component
import java.util.*

class BrowserTab(
  val isPrivate: Boolean = false
) {
  val id: UUID = UUID.randomUUID()

  val view = BrowserView(isPrivate)

  val controller = BrowserController(view)

  val component: Component
    get() = view.component

  var title: String
    get() = controller.state.title
    set(value) {
      controller.state.title = value
    }

  var url: String
    get() = controller.state.url
    set(value) = controller.open(value)

  val state: BrowserState
    get() = controller.state

  var lastActivatedAt: Long = 0
    private set

  fun activate() {
    lastActivatedAt = System.nanoTime()
    view.activate()
  }

  fun suspend() = view.suspend()

  val isLoaded: Boolean
    get() = view.isLoaded

  fun dispose() = controller.dispose()

  override fun toString(): String = title
}

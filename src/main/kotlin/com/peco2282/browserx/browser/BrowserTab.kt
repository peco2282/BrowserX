package com.peco2282.browserx.browser

import java.awt.Component
import java.util.*

class BrowserTab {
  val id: UUID = UUID.randomUUID()

  val view = BrowserView()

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

  fun dispose() = controller.dispose()

  override fun toString(): String = title
}
package com.peco2282.browserx.browser

import org.cef.browser.CefRequestContext
import org.cef.network.CefCookieManager

object BrowserPrivacy {
  fun clearCookiesAndConnections(onComplete: () -> Unit = {}) {
    CefCookieManager.getGlobalManager().deleteCookies("", "")
    CefRequestContext.getGlobalContext().ClearCertificateExceptions(null)
    CefRequestContext.getGlobalContext().CloseAllConnections {
      onComplete()
    }
  }
}

package com.peco2282.browserx.browser

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.peco2282.browserx.MessageBundle
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel

class BrowserXConfigurable : Configurable {
  private val homeField = JBTextField()
  private val searchField = JBTextField()
  private val restoreTabs = JBCheckBox(MessageBundle.message("settings.restore.tabs"))
  private val historyEnabled = JBCheckBox(MessageBundle.message("settings.history.enabled"))
  private val historyLimit = JSpinner(SpinnerNumberModel(1000, 0, 10_000, 100))
  private val downloadDirectory = JBTextField()
  private val maxLoadedTabs = JSpinner(SpinnerNumberModel(8, 1, 50, 1))
  private var panel: JPanel? = null

  override fun getDisplayName(): String = "BrowserX"

  override fun createComponent(): JComponent {
    val result = JPanel(GridBagLayout())
    var row = 0

    fun addRow(label: String, component: JComponent) {
      result.add(
        JBLabel(label),
        GridBagConstraints().apply {
          gridx = 0
          gridy = row
          anchor = GridBagConstraints.WEST
          insets = Insets(4, 4, 4, 12)
        }
      )
      result.add(
        component,
        GridBagConstraints().apply {
          gridx = 1
          gridy = row++
          weightx = 1.0
          fill = GridBagConstraints.HORIZONTAL
          insets = Insets(4, 4, 4, 4)
        }
      )
    }

    addRow(MessageBundle.message("settings.home.url"), homeField)
    addRow(MessageBundle.message("settings.search.url"), searchField)
    addRow(MessageBundle.message("settings.history.limit"), historyLimit)
    addRow(MessageBundle.message("settings.download.directory"), downloadDirectory)
    addRow(MessageBundle.message("settings.loaded.tabs"), maxLoadedTabs)

    result.add(
      restoreTabs,
      GridBagConstraints().apply {
        gridx = 0
        gridy = row++
        gridwidth = 2
        anchor = GridBagConstraints.WEST
        insets = Insets(4, 4, 4, 4)
      }
    )
    result.add(
      historyEnabled,
      GridBagConstraints().apply {
        gridx = 0
        gridy = row++
        gridwidth = 2
        anchor = GridBagConstraints.WEST
        insets = Insets(4, 4, 4, 4)
      }
    )
    result.add(
      JPanel(),
      GridBagConstraints().apply {
        gridx = 0
        gridy = row
        gridwidth = 2
        weighty = 1.0
        fill = GridBagConstraints.BOTH
      }
    )

    panel = result
    reset()
    return result
  }

  override fun isModified(): Boolean {
    val state = BrowserXSettings.getInstance().state
    return homeField.text.trim() != state.homeUrl ||
        searchField.text.trim() != state.searchUrl ||
        restoreTabs.isSelected != state.restoreTabs ||
        historyEnabled.isSelected != state.historyEnabled ||
        historyLimit.value != state.historyLimit ||
        downloadDirectory.text.trim() != state.downloadDirectory ||
        maxLoadedTabs.value != state.maxLoadedTabs
  }

  override fun apply() {
    val home = homeField.text.trim()
    val search = searchField.text.trim()
    if (home.isEmpty() || !hasSupportedScheme(home)) {
      throw ConfigurationException(MessageBundle.message("settings.invalid.home"))
    }
    if (!search.contains("{query}") || !hasSupportedScheme(search)) {
      throw ConfigurationException(MessageBundle.message("settings.invalid.search"))
    }

    val state = BrowserXSettings.getInstance().state
    state.homeUrl = home
    state.searchUrl = search
    state.restoreTabs = restoreTabs.isSelected
    state.historyEnabled = historyEnabled.isSelected
    state.historyLimit = historyLimit.value as Int
    state.downloadDirectory = downloadDirectory.text.trim()
    state.maxLoadedTabs = maxLoadedTabs.value as Int
    while (state.histories.size > state.historyLimit) {
      state.histories.removeAt(state.histories.lastIndex)
    }
  }

  override fun reset() {
    val state = BrowserXSettings.getInstance().state
    homeField.text = state.homeUrl
    searchField.text = state.searchUrl
    restoreTabs.isSelected = state.restoreTabs
    historyEnabled.isSelected = state.historyEnabled
    historyLimit.value = state.historyLimit.coerceIn(0, 10_000)
    downloadDirectory.text = state.downloadDirectory
    maxLoadedTabs.value = state.maxLoadedTabs.coerceIn(1, 50)
  }

  override fun disposeUIResources() {
    panel = null
  }

  private fun hasSupportedScheme(value: String): Boolean =
    value.startsWith("https://", ignoreCase = true) ||
        value.startsWith("http://", ignoreCase = true) ||
        value.startsWith("file://", ignoreCase = true) ||
        value.startsWith("about:", ignoreCase = true)

  private class ConfigurationException(message: String) :
    com.intellij.openapi.options.ConfigurationException(message)
}

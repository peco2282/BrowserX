package com.peco2282.browserx.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindowManager
import com.peco2282.browserx.MessageBundle
import com.peco2282.browserx.browser.BrowserManager

class OpenInBrowserXAction : DumbAwareAction() {
  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

  override fun update(event: AnActionEvent) {
    event.presentation.isEnabledAndVisible =
      event.project != null && BrowserXTargetResolver.resolve(event) != null
  }

  override fun actionPerformed(event: AnActionEvent) {
    val project = event.project ?: return
    val target = BrowserXTargetResolver.resolve(event) ?: return
    val toolWindow = ToolWindowManager.getInstance(project).getToolWindow(MessageBundle.message("plugin.group"))
    val open: () -> Unit = { project.service<BrowserManager>().newTab(target) }
    if (toolWindow == null) {
      open()
    } else {
      toolWindow.activate(open)
    }
  }
}

private object BrowserXTargetResolver {
  private val supportedHtmlExtensions = setOf("html", "htm", "xhtml", "svg")
  private val urlRegex = Regex("""(?i)(?:https?|file)://[^\s<>"']+""")
  private val trailingPunctuation = charArrayOf('.', ',', ';', ':', ')', ']', '}')

  fun resolve(event: AnActionEvent): String? {
    resolveFile(event.getData(CommonDataKeys.VIRTUAL_FILE))?.let { return it }

    val editor = event.getData(CommonDataKeys.EDITOR) ?: return null
    editor.selectionModel.selectedText
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { selected ->
        extractUrl(selected)?.let { return it }
        if (looksLikeAddress(selected)) return selected
      }

    val document = editor.document
    if (document.textLength == 0) return null
    val offset = editor.caretModel.offset.coerceAtMost(document.textLength - 1)
    val line = document.getLineNumber(offset)
    val lineStart = document.getLineStartOffset(line)
    val lineEnd = document.getLineEndOffset(line)
    val text = document.getText(TextRange(lineStart, lineEnd))
    val relativeOffset = offset - lineStart
    return urlRegex.findAll(text)
      .firstOrNull { relativeOffset in it.range.first..(it.range.last + 1) }
      ?.value
      ?.trimEnd(*trailingPunctuation)
  }

  private fun resolveFile(file: VirtualFile?): String? {
    if (file == null || file.isDirectory) return null
    val extension = file.extension?.lowercase() ?: return null
    return file.url.takeIf { extension in supportedHtmlExtensions }
  }

  private fun extractUrl(text: String): String? =
    urlRegex.find(text)?.value?.trimEnd(*trailingPunctuation)

  private fun looksLikeAddress(text: String): Boolean =
    !text.contains('\n') &&
        !text.contains(' ') &&
        (text.contains('.') || text.startsWith("localhost", ignoreCase = true))
}

package com.tideng.schedule.desktop.platform

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.URI

/** 桌面端剪贴板、浏览器和系统信息的小封装。 */
object DesktopActions {

    fun openUrl(url: String): Boolean {
        return runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun copyText(text: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard
                .setContents(StringSelection(text), null)
        }
    }

    fun osDescription(): String {
        return listOf(
            System.getProperty("os.name").orEmpty(),
            System.getProperty("os.version").orEmpty(),
            "(${System.getProperty("os.arch").orEmpty()})"
        ).filter { it.isNotBlank() }.joinToString(" ")
    }
}

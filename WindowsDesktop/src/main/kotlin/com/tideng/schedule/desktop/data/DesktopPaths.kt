package com.tideng.schedule.desktop.data

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest

/**
 * 桌面端数据目录：
 * Windows 放 %APPDATA%\TideSchedule，其他系统退到 ~/.config/TideSchedule。
 * 开发时可以用 -Dtideschedule.dataDir=... 指到临时目录。
 */
object DesktopPaths {

    val root: Path by lazy {
        val override = System.getProperty("tideschedule.dataDir")
            ?.takeIf { it.isNotBlank() }
            ?: System.getenv("TIDESCHEDULE_DATA_DIR")?.takeIf { it.isNotBlank() }
        val dir = if (override != null) {
            Paths.get(override)
        } else {
            val appData = System.getenv("APPDATA")
            val base = if (!appData.isNullOrBlank()) {
                Paths.get(appData)
            } else {
                Paths.get(System.getProperty("user.home"), ".config")
            }
            base.resolve("TideSchedule")
        }
        Files.createDirectories(dir)
        dir
    }

    val accountsFile: Path get() = root.resolve("accounts.json")
    val sessionFile: Path get() = root.resolve("session.json")
    val settingsFile: Path get() = root.resolve("settings.json")

    fun cacheFile(accountId: String?): Path {
        if (accountId.isNullOrBlank()) return root.resolve("timetable_cache.json")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
        val suffix = digest.take(8).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return root.resolve("timetable_cache_$suffix.json")
    }
}

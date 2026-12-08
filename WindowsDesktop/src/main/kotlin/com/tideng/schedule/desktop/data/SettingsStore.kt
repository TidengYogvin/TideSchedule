package com.tideng.schedule.desktop.data

import org.json.JSONObject

class SettingsStore {

    @Synchronized
    fun load(): AppSettings {
        val root = JsonFiles.readObject(DesktopPaths.settingsFile) ?: return AppSettings()
        val theme = when (root.optString("theme", "system")) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        return AppSettings(
            themeMode = theme,
            liquidGlass = root.optBoolean("liquidGlass", true),
            ignoredUpdateVersion = root.optString("ignoredUpdateVersion", "")
        )
    }

    @Synchronized
    fun save(settings: AppSettings) {
        val root = JSONObject().apply {
            put("version", 1)
            put(
                "theme",
                when (settings.themeMode) {
                    ThemeMode.LIGHT -> "light"
                    ThemeMode.DARK -> "dark"
                    ThemeMode.SYSTEM -> "system"
                }
            )
            put("liquidGlass", settings.liquidGlass)
            put("ignoredUpdateVersion", settings.ignoredUpdateVersion)
        }
        runCatching { JsonFiles.writeObject(DesktopPaths.settingsFile, root) }
            .onFailure { it.printStackTrace() }
    }
}

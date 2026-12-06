package com.tideng.schedule.data

import android.content.Context

class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("tide_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val mode = when (prefs.getString(KEY_THEME, "system")) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        return AppSettings(
            themeMode = mode,
            liquidGlass = prefs.getBoolean(KEY_GLASS, true)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(
                KEY_THEME,
                when (settings.themeMode) {
                    ThemeMode.LIGHT -> "light"
                    ThemeMode.DARK -> "dark"
                    ThemeMode.SYSTEM -> "system"
                }
            )
            .putBoolean(KEY_GLASS, settings.liquidGlass)
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_GLASS = "liquid_glass"
    }
}

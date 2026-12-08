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
        val columns = when (prefs.getString(KEY_COLUMNS, "two")) {
            "five" -> ColumnMode.FIVE
            "seven" -> ColumnMode.SEVEN
            else -> ColumnMode.TWO
        }
        return AppSettings(
            themeMode = mode,
            liquidGlass = prefs.getBoolean(KEY_GLASS, true),
            columnMode = columns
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
            .putString(
                KEY_COLUMNS,
                when (settings.columnMode) {
                    ColumnMode.TWO -> "two"
                    ColumnMode.FIVE -> "five"
                    ColumnMode.SEVEN -> "seven"
                }
            )
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_GLASS = "liquid_glass"
        const val KEY_COLUMNS = "column_mode"
    }
}

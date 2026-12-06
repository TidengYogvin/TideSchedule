package com.tideng.schedule.data

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val liquidGlass: Boolean = true
)

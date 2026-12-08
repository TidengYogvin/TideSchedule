package com.tideng.schedule.data

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class ColumnMode {
    TWO,
    FIVE,
    SEVEN
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val liquidGlass: Boolean = true,
    val columnMode: ColumnMode = ColumnMode.TWO
)

package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.model.Timetable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val liquidGlass: Boolean = true,
    /** 「本次忽略此版本」记下的版本号；全局生效，与账号无关。 */
    val ignoredUpdateVersion: String = ""
)

data class SavedAccount(
    val studentId: String,
    val alias: String = "",
    val lastLoginAt: Long = 0L
) {
    val displayName: String
        get() = alias.ifBlank { maskStudentId(studentId) }
}

fun maskStudentId(studentId: String): String {
    if (studentId.length <= 4) return studentId
    if (studentId.length <= 8) {
        return studentId.take(2) + "****" + studentId.takeLast(2)
    }
    return studentId.take(3) + "****" + studentId.takeLast(3)
}

data class CachedSchedule(
    val schoolWeek: String,
    val term: String,
    val weekOptions: List<Timetable.Option>,
    val weeks: Map<String, Timetable>,
    val savedAt: Long = System.currentTimeMillis()
)

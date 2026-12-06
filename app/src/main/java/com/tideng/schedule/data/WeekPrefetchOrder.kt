package com.tideng.schedule.data

/**
 * 后台补齐全学期时的周次顺序：
 * 当前周 → 前一周 → 后一周 → 之后所有周 → 之前所有周。
 * 周次顺序沿用学校 `ddl_周数` 下拉框的排列。
 */
internal fun prefetchWeekOrder(currentWeek: String, weekValues: List<String>): List<String> {
    val weeks = weekValues.filter { it.isNotBlank() }.distinct()
    val current = weeks.indexOf(currentWeek)
    if (current < 0) return weeks

    return buildList(weeks.size) {
        add(weeks[current])
        if (current > 0) add(weeks[current - 1])
        if (current + 1 < weeks.size) add(weeks[current + 1])
        for (i in current + 2 until weeks.size) add(weeks[i])
        for (i in current - 2 downTo 0) add(weeks[i])
    }
}

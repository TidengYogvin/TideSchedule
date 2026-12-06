package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.model.Timetable
import org.json.JSONArray
import org.json.JSONObject

/**
 * 按账号 + 周次缓存到本地文件，文件名用学号哈希，不在文件名里暴露学号。
 * 文件结构与 Android 端保持 version 1。
 */
class TimetableCache {

    fun load(accountId: String?): CachedSchedule? {
        val file = DesktopPaths.cacheFile(accountId)
        val root = JsonFiles.readObject(file) ?: return null
        return try {
            if (root.optInt("version", 0) != 1) return null

            val weeksObj = root.optJSONObject("weeks") ?: JSONObject()
            val weeks = LinkedHashMap<String, Timetable>()
            val keys = weeksObj.keys()
            while (keys.hasNext()) {
                val week = keys.next()
                val obj = weeksObj.optJSONObject(week) ?: continue
                weeks[week] = TimetableJson.fromJson(obj)
            }
            if (weeks.isEmpty()) return null

            val options = optionsFromJson(root.optJSONArray("weekOptions")).ifEmpty {
                weeks.values.firstOrNull()?.weekOptions.orEmpty()
            }
            CachedSchedule(
                schoolWeek = root.optString("schoolWeek", ""),
                term = root.optString("term", weeks.values.firstOrNull()?.term ?: ""),
                weekOptions = options,
                weeks = weeks,
                savedAt = root.optLong("savedAt", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun save(accountId: String?, schedule: CachedSchedule) {
        val root = JSONObject().apply {
            put("version", 1)
            put("savedAt", schedule.savedAt)
            put("schoolWeek", schedule.schoolWeek)
            put("term", schedule.term)
            put("weekOptions", JSONArray().apply {
                for (option in schedule.weekOptions) {
                    put(JSONObject().put("value", option.value).put("label", option.label))
                }
            })
            put("weeks", JSONObject().apply {
                for ((week, timetable) in schedule.weeks) {
                    put(week, TimetableJson.toJson(timetable))
                }
            })
        }
        JsonFiles.writeObject(DesktopPaths.cacheFile(accountId), root)
    }

    fun clear(accountId: String?) {
        JsonFiles.delete(DesktopPaths.cacheFile(accountId))
    }

    private fun optionsFromJson(arr: JSONArray?): List<Timetable.Option> {
        if (arr == null) return emptyList()
        val out = ArrayList<Timetable.Option>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(Timetable.Option(o.optString("value", ""), o.optString("label", "")))
        }
        return out
    }
}

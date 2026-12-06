package com.tideng.schedule.data

import android.content.Context
import com.tideng.schedule.core.model.Timetable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets

data class CachedSchedule(
    val schoolWeek: String,
    val term: String,
    val weekOptions: List<Timetable.Option>,
    val weeks: Map<String, Timetable>,
    val savedAt: Long = System.currentTimeMillis()
)

/**
 * 按周缓存，写到应用内部文件；不引入 Room。
 * 文件写坏了就当没有缓存，不要让整个 App 打不开。
 */
class TimetableCache(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val tmpFile = File(file.parentFile, "$FILE_NAME.tmp")

    fun load(): CachedSchedule? {
        if (!file.exists()) return null
        return try {
            val root = JSONObject(file.readText(StandardCharsets.UTF_8))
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
                weeks.values.firstOrNull()?.weekOptions?.toList() ?: emptyList()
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

    fun save(schedule: CachedSchedule) {
        val root = JSONObject().apply {
            put("version", 1)
            put("savedAt", schedule.savedAt)
            put("schoolWeek", schedule.schoolWeek)
            put("term", schedule.term)
            put("weekOptions", JSONArray().apply {
                for (opt in schedule.weekOptions) {
                    put(JSONObject().put("value", opt.value).put("label", opt.label))
                }
            })
            put("weeks", JSONObject().apply {
                for ((week, timetable) in schedule.weeks) {
                    put(week, TimetableJson.toJson(timetable))
                }
            })
        }

        tmpFile.writeText(root.toString(), StandardCharsets.UTF_8)
        if (!tmpFile.renameTo(file)) {
            file.delete()
            if (!tmpFile.renameTo(file)) {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
            }
        }
    }

    fun clear() {
        file.delete()
        tmpFile.delete()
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

    private companion object {
        const val FILE_NAME = "timetable_cache.json"
    }
}

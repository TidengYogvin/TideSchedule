package com.tideng.schedule.data

import android.content.Context
import com.tideng.schedule.core.model.Timetable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class CachedSchedule(
    val schoolWeek: String,
    val term: String,
    val weekOptions: List<Timetable.Option>,
    val weeks: Map<String, Timetable>,
    val savedAt: Long = System.currentTimeMillis()
)

/**
 * 按账号 + 周次缓存，写到应用内部文件；不引入 Room。
 * 文件名用学号哈希，避免在文件列表里暴露学号。
 */
class TimetableCache(context: Context) {

    private val dir = context.applicationContext.filesDir

    fun load(accountId: String?): CachedSchedule? {
        val file = fileFor(accountId)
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

    fun save(accountId: String?, schedule: CachedSchedule) {
        val file = fileFor(accountId)
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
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

    fun clear(accountId: String?) {
        val file = fileFor(accountId)
        file.delete()
        File(file.parentFile, "${file.name}.tmp").delete()
    }

    private fun fileFor(accountId: String?): File {
        if (accountId.isNullOrBlank()) return File(dir, LEGACY_FILE_NAME)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(accountId.toByteArray(StandardCharsets.UTF_8))
        val suffix = digest.take(8).joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        }
        return File(dir, "timetable_cache_$suffix.json")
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
        const val LEGACY_FILE_NAME = "timetable_cache.json"
    }
}

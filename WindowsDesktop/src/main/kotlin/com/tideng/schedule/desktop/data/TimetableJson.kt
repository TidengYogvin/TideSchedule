package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.model.Course
import com.tideng.schedule.core.model.Timetable
import org.json.JSONArray
import org.json.JSONObject

/** 与 Android 端共用同一套缓存字段，方便以后迁移或同步。 */
object TimetableJson {

    fun toJson(t: Timetable): JSONObject = JSONObject().apply {
        put("week", t.week)
        put("term", t.term)
        put("headers", JSONArray().apply {
            for (h in t.headers) put(h)
        })
        put("weekOptions", optionsToJson(t.weekOptions))
        put("termOptions", optionsToJson(t.termOptions))
        put("items", JSONArray().apply {
            for (c in t.items) put(courseToJson(c))
        })
    }

    fun fromJson(o: JSONObject): Timetable = Timetable().apply {
        week = o.optString("week", "")
        term = o.optString("term", "")

        val headers = o.optJSONArray("headers")
        if (headers != null) {
            for (i in 0 until headers.length()) this.headers.add(headers.optString(i, ""))
        }
        this.weekOptions.addAll(optionsFromJson(o.optJSONArray("weekOptions")))
        this.termOptions.addAll(optionsFromJson(o.optJSONArray("termOptions")))

        val items = o.optJSONArray("items")
        if (items != null) {
            for (i in 0 until items.length()) {
                items.optJSONObject(i)?.let { this.items.add(courseFromJson(it)) }
            }
        }
    }

    private fun courseToJson(c: Course): JSONObject = JSONObject().apply {
        put("weekday", c.weekday)
        put("rowIndex", c.rowIndex)
        put("periodLabel", c.periodLabel ?: "")
        put("periodText", c.periodText ?: "")
        put("from", c.from)
        put("to", c.to)
        put("courseName", c.courseName ?: "")
        put("teacher", c.teacher ?: "")
        put("teacherNo", c.teacherNo ?: "")
        put("room", c.room ?: "")
        put("campus", c.campus ?: "")
        put("date", c.date ?: "")
    }

    private fun courseFromJson(o: JSONObject): Course = Course().apply {
        weekday = o.optInt("weekday", 0)
        rowIndex = o.optInt("rowIndex", 0)
        periodLabel = o.optString("periodLabel", "")
        periodText = o.optString("periodText", "")
        from = o.optInt("from", -1)
        to = o.optInt("to", -1)
        courseName = o.optString("courseName", "")
        teacher = o.optString("teacher", "")
        teacherNo = o.optString("teacherNo", "")
        room = o.optString("room", "")
        campus = o.optString("campus", "")
        date = o.optString("date", "")
    }

    private fun optionsToJson(options: List<Timetable.Option>): JSONArray = JSONArray().apply {
        for (option in options) {
            put(JSONObject().put("value", option.value).put("label", option.label))
        }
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

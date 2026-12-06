package com.tideng.schedule.data

import android.content.Context
import com.tideng.schedule.core.CookieJar
import org.json.JSONObject

/**
 * 只持久化会话 cookie；密码永远不落盘。
 * 学号由 AccountStore 单独保存，用于登录页选择和备注。
 * 退出登录时 clear()，清掉 ASP.NET_SessionId。
 */
class SessionStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(jar: CookieJar) {
        val obj = JSONObject()
        for ((name, value) in jar.asMap()) obj.put(name, value)
        prefs.edit().putString(KEY_COOKIES, obj.toString()).commit()
    }

    fun load(): CookieJar? {
        val raw = prefs.getString(KEY_COOKIES, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val jar = CookieJar()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                jar.put(name, obj.optString(name, ""))
            }
            if (jar.header().isEmpty()) null else jar
        } catch (_: Exception) {
            null
        }
    }

    fun clear() {
        prefs.edit().remove(KEY_COOKIES).commit()
    }

    private companion object {
        const val PREFS = "tide_session"
        const val KEY_COOKIES = "cookies"
    }
}

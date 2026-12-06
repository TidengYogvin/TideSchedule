package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.CookieJar
import org.json.JSONObject

/** 只持久化会话 cookie，密码不落盘。 */
class SessionStore {

    @Synchronized
    fun save(jar: CookieJar) {
        val cookies = JSONObject()
        for ((name, value) in jar.asMap()) cookies.put(name, value)
        val root = JSONObject().apply {
            put("version", 1)
            put("cookies", cookies)
        }
        runCatching { JsonFiles.writeObject(DesktopPaths.sessionFile, root) }
            .onFailure { it.printStackTrace() }
    }

    @Synchronized
    fun load(): CookieJar? {
        val root = JsonFiles.readObject(DesktopPaths.sessionFile) ?: return null
        val obj = root.optJSONObject("cookies") ?: return null
        val jar = CookieJar()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            jar.put(name, obj.optString(name, ""))
        }
        return if (jar.header().isEmpty()) null else jar
    }

    @Synchronized
    fun clear() {
        JsonFiles.delete(DesktopPaths.sessionFile)
    }
}

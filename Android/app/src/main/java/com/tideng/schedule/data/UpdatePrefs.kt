package com.tideng.schedule.data

import android.content.Context

/**
 * 只记住「本次忽略此版本」的版本号。
 * 全局存储、与账号无关：换账号后依然生效；只有出现更新的版本才会再次提醒。
 */
class UpdatePrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ignoredVersion(): String =
        prefs.getString(KEY_IGNORED, "").orEmpty()

    fun ignoreVersion(version: String) {
        prefs.edit().putString(KEY_IGNORED, version).apply()
    }

    private companion object {
        const val PREFS = "tide_update"
        const val KEY_IGNORED = "ignored_version"
    }
}

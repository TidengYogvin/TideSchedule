package com.tideng.schedule.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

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

/**
 * 本地账号列表：只存学号、备注和最后登录时间，密码永远不落盘。
 * 学号是登录页免重复输入的必要信息，界面展示时统一打码。
 */
class AccountStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun accounts(): List<SavedAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<SavedAccount>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("studentId", "").trim()
                if (id.isBlank()) continue
                out.add(
                    SavedAccount(
                        studentId = id,
                        alias = obj.optString("alias", "").trim(),
                        lastLoginAt = obj.optLong("lastLoginAt", 0L)
                    )
                )
            }
            out.sortedByDescending { it.lastLoginAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun rememberLogin(studentId: String): SavedAccount {
        val id = studentId.trim()
        val now = System.currentTimeMillis()
        val list = accounts().toMutableList()
        val index = list.indexOfFirst { it.studentId == id }
        val account = if (index >= 0) {
            list[index].copy(lastLoginAt = now).also { list[index] = it }
        } else {
            SavedAccount(studentId = id, lastLoginAt = now).also { list.add(it) }
        }
        save(list)
        prefs.edit().putString(KEY_CURRENT, id).apply()
        return account
    }

    fun updateAlias(studentId: String, alias: String) {
        val list = accounts().toMutableList()
        val index = list.indexOfFirst { it.studentId == studentId }
        if (index < 0) return
        list[index] = list[index].copy(alias = alias.trim())
        save(list)
    }

    fun remove(studentId: String) {
        save(accounts().filterNot { it.studentId == studentId })
        if (currentAccountId() == studentId) {
            prefs.edit().remove(KEY_CURRENT).apply()
        }
    }

    fun currentAccountId(): String = prefs.getString(KEY_CURRENT, "").orEmpty()

    fun setCurrentAccountId(studentId: String?) {
        prefs.edit().apply {
            if (studentId.isNullOrBlank()) remove(KEY_CURRENT)
            else putString(KEY_CURRENT, studentId)
        }.apply()
    }

    private fun save(list: List<SavedAccount>) {
        val arr = JSONArray()
        for (account in list.sortedByDescending { it.lastLoginAt }) {
            arr.put(
                JSONObject().apply {
                    put("studentId", account.studentId)
                    put("alias", account.alias)
                    put("lastLoginAt", account.lastLoginAt)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    private companion object {
        const val PREFS = "tide_accounts"
        const val KEY_ACCOUNTS = "accounts"
        const val KEY_CURRENT = "current_student_id"
    }
}

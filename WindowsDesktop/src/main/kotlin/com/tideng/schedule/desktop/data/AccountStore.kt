package com.tideng.schedule.desktop.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 账号列表只存学号、备注和最后登录时间，密码永远不落盘。
 * 数据在 %APPDATA%\TideSchedule\accounts.json。
 */
class AccountStore {

    @Synchronized
    fun accounts(): List<SavedAccount> {
        val root = JsonFiles.readObject(DesktopPaths.accountsFile) ?: return emptyList()
        val arr = root.optJSONArray("accounts") ?: return emptyList()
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
        return out.sortedByDescending { it.lastLoginAt }
    }

    @Synchronized
    fun currentAccountId(): String {
        return JsonFiles.readObject(DesktopPaths.accountsFile)
            ?.optString("current", "")
            .orEmpty()
    }

    @Synchronized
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
        save(list, id)
        return account
    }

    @Synchronized
    fun updateAlias(studentId: String, alias: String) {
        val list = accounts().toMutableList()
        val index = list.indexOfFirst { it.studentId == studentId }
        if (index < 0) return
        list[index] = list[index].copy(alias = alias.trim())
        save(list, currentAccountId())
    }

    @Synchronized
    fun remove(studentId: String) {
        val current = currentAccountId()
        save(accounts().filterNot { it.studentId == studentId }, current.takeIf { it != studentId }.orEmpty())
    }

    @Synchronized
    fun setCurrentAccountId(studentId: String?) {
        save(accounts(), studentId.orEmpty())
    }

    private fun save(list: List<SavedAccount>, current: String) {
        val accounts = JSONArray()
        for (account in list.sortedByDescending { it.lastLoginAt }) {
            accounts.put(
                JSONObject().apply {
                    put("studentId", account.studentId)
                    put("alias", account.alias)
                    put("lastLoginAt", account.lastLoginAt)
                }
            )
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("current", current)
            put("accounts", accounts)
        }
        runCatching { JsonFiles.writeObject(DesktopPaths.accountsFile, root) }
            .onFailure { it.printStackTrace() }
    }
}

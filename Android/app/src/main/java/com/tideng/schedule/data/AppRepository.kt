package com.tideng.schedule.data

import android.content.Context
import com.tideng.schedule.core.AicClient
import com.tideng.schedule.core.CookieJar
import com.tideng.schedule.core.TimetablePage
import com.tideng.schedule.core.model.Timetable
import java.io.IOException

class LoginException(message: String) : IOException(message)

/**
 * 把 core 的同步网络调用、会话持久化、账号和按周缓存串起来。
 * 所有网络方法都在 IO 线程调用；这里不碰 UI。
 */
class AppRepository(context: Context) {

    private val client = AicClient()
    private val sessionStore = SessionStore(context)
    private val accountStore = AccountStore(context)
    private val cache = TimetableCache(context)

    /** 切周 postback 依赖共享的 viewstate，手动切周和后台补缓存必须串行 */
    private val timetableLock = Any()
    private var sessionGeneration = 0

    @Volatile private var jar: CookieJar? = null
    @Volatile private var loginPage: AicClient.LoginPage? = null
    @Volatile private var timetablePage: TimetablePage? = null
    @Volatile private var currentAccountId: String = accountStore.currentAccountId()
    @Volatile private var cached: CachedSchedule? = cache.load(currentAccountId)

    fun cachedSchedule(): CachedSchedule? = cached

    fun cachedTimetable(week: String): Timetable? = cached?.weeks?.get(week)

    fun hasSession(): Boolean {
        if (jar == null) jar = sessionStore.load()
        return jar != null
    }

    fun currentAccountId(): String = currentAccountId

    fun savedAccounts(): List<SavedAccount> = accountStore.accounts()

    fun updateAlias(studentId: String, alias: String) {
        accountStore.updateAlias(studentId, alias)
    }

    /** 每次换验证码都必须换一个新的 CookieJar，否则图不会变 */
    fun newLoginPage(): AicClient.LoginPage {
        val page = client.openLoginPage()
        loginPage = page
        return page
    }

    fun login(username: String, password: String, code: String): TimetablePage =
        synchronized(timetableLock) {
            sessionGeneration++
            val page = loginPage ?: throw LoginException("验证码还没加载好，请点图片重试")
            val result = client.login(page, username, password, code)
            if (!result.ok) {
                throw LoginException(result.message.ifBlank { "登录没成功，请检查学号、密码和验证码" })
            }

            val newJar = page.jar
            sessionStore.save(newJar)
            jar = newJar
            loginPage = null

            val accountId = username.trim()
            accountStore.rememberLogin(accountId)
            currentAccountId = accountId
            cached = cache.load(accountId)
            timetablePage = null

            val tp = client.fetchTimetablePage(newJar)
            timetablePage = tp
            mergeSchoolPage(tp.timetable)
            tp
        }

    /** 重新 GET 课表页，拿到学校当前周；刷新/启动时用 */
    fun refreshSchoolWeek(): TimetablePage = synchronized(timetableLock) {
        val current = jar ?: sessionStore.load()
            ?: throw AicClient.SessionExpiredException("登录已过期，请重新登录")
        try {
            val tp = client.fetchTimetablePage(current)
            jar = current
            timetablePage = tp
            mergeSchoolPage(tp.timetable)
            tp
        } catch (e: AicClient.SessionExpiredException) {
            clearSession()
            throw e
        }
    }

    /** 切周：用上一页的 viewstate 回发；成功后必须换成新页面的状态 */
    fun switchWeek(week: String): TimetablePage = synchronized(timetableLock) {
        try {
            switchWeekLocked(week)
        } catch (e: AicClient.SessionExpiredException) {
            clearSession()
            throw e
        }
    }

    private fun switchWeekLocked(week: String): TimetablePage {
        val current = jar ?: sessionStore.load()
            ?: throw AicClient.SessionExpiredException("登录已过期，请重新登录")
        val page = timetablePage ?: client.fetchTimetablePage(current).also {
            timetablePage = it
            mergeSchoolPage(it.timetable)
        }
        val tp = client.switchWeek(current, page, week)
        jar = current
        timetablePage = tp
        mergeWeekPage(tp.timetable)
        return tp
    }

    /**
     * 静默补齐整个学期：当前周 → 前一周 → 后一周 → 之后所有周 → 之前所有周。
     * 已缓存的周跳过；每次只发一个请求，并与手动切周互斥。
     * 完成后切回学校当前周，避免学校会话停在第 1 周影响下次默认周。
     */
    fun prefetchSemester(
        accountId: String,
        currentWeek: String,
        shouldContinue: () -> Boolean
    ) {
        if (currentWeek.isBlank()) return

        val generation = synchronized(timetableLock) { sessionGeneration }
        val order = synchronized(timetableLock) {
            val options = timetablePage?.timetable?.weekOptions
                ?.takeIf { it.isNotEmpty() }
                ?: cached?.weekOptions.orEmpty()
            prefetchWeekOrder(currentWeek, options.map { it.value })
        }

        var fetchedAny = false
        try {
            for (week in order) {
                if (!shouldContinue()) return
                var fetched = false
                synchronized(timetableLock) {
                    if (generation != sessionGeneration || currentAccountId != accountId) return
                    if (cached?.weeks?.containsKey(week) == true) return@synchronized
                    switchWeek(week)
                    fetched = true
                }
                if (fetched) {
                    fetchedAny = true
                    Thread.sleep(PREFETCH_INTERVAL_MS)
                }
            }
        } finally {
            if (fetchedAny && shouldContinue()) {
                synchronized(timetableLock) {
                    if (generation == sessionGeneration && currentAccountId == accountId) {
                        runCatching { switchWeek(currentWeek) }
                    }
                }
            }
        }
    }

    /** 只清当前账号的本地课表，不动登录状态 */
    fun clearCache() = synchronized(timetableLock) {
        sessionGeneration++
        cache.clear(currentAccountId)
        cached = null
    }

    /**
     * 退出当前会话，但保留已保存账号和各自课表缓存。
     * 下次选中同一账号登录时可以直接看到上次的课表。
     */
    fun logout() = synchronized(timetableLock) {
        sessionGeneration++
        clearSession()
        timetablePage = null
        cached = null
        currentAccountId = ""
        accountStore.setCurrentAccountId(null)
    }

    /** 移除账号时连它的本地课表一起清掉，不碰其他账号 */
    fun removeAccount(studentId: String) = synchronized(timetableLock) {
        if (currentAccountId == studentId) sessionGeneration++
        accountStore.remove(studentId)
        cache.clear(studentId)
        if (currentAccountId == studentId) {
            clearSession()
            timetablePage = null
            cached = null
            currentAccountId = ""
        }
    }

    private fun clearSession() {
        sessionStore.clear()
        jar = null
        loginPage = null
    }

    private fun mergeSchoolPage(tt: Timetable) {
        val old = cached
        val sameTerm = old != null && old.term == tt.term
        val weeks = LinkedHashMap<String, Timetable>()
        if (sameTerm) weeks.putAll(old.weeks)
        if (tt.week.isNotBlank()) weeks[tt.week] = tt
        cached = CachedSchedule(
            schoolWeek = tt.week,
            term = tt.term.ifBlank { old?.term ?: "" },
            weekOptions = if (tt.weekOptions.isNotEmpty()) tt.weekOptions
            else old?.weekOptions ?: emptyList(),
            weeks = weeks
        )
        val snapshot = cached ?: return
        try {
            cache.save(currentAccountId, snapshot)
        } catch (_: Exception) {
            // 缓存写失败不影响这次登录/刷新
        }
    }

    private fun mergeWeekPage(tt: Timetable) {
        val old = cached
        val sameTerm = old == null || old.term == tt.term
        val weeks = LinkedHashMap<String, Timetable>()
        if (sameTerm && old != null) weeks.putAll(old.weeks)
        if (tt.week.isNotBlank()) weeks[tt.week] = tt
        cached = CachedSchedule(
            schoolWeek = old?.schoolWeek?.ifBlank { tt.week } ?: tt.week,
            term = tt.term.ifBlank { old?.term ?: "" },
            weekOptions = if (tt.weekOptions.isNotEmpty()) tt.weekOptions
            else old?.weekOptions ?: emptyList(),
            weeks = weeks
        )
        val snapshot = cached ?: return
        try {
            cache.save(currentAccountId, snapshot)
        } catch (_: Exception) {
            // 缓存写失败不影响这次切周
        }
    }

    private companion object {
        const val PREFETCH_INTERVAL_MS = 200L
    }
}

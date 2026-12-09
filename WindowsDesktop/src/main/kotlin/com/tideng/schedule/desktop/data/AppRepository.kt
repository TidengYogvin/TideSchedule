package com.tideng.schedule.desktop.data

import com.tideng.schedule.core.AicClient
import com.tideng.schedule.core.CookieJar
import com.tideng.schedule.core.TimetablePage
import com.tideng.schedule.core.model.Timetable
import java.io.IOException
import java.util.Base64
import kotlin.random.Random

class LoginException(message: String) : IOException(message)

/**
 * 一轮学期预抓的结果：能一眼看出成功/失败了哪些周。
 */
data class PrefetchResult(
    val succeeded: List<String>,
    val failed: List<String>,
    val cancelled: Boolean
)

data class CaptchaPage(
    val page: AicClient.LoginPage,
    val dataUrl: String
)

/**
 * 桌面端数据仓库：同步网络调用 + 文件会话/账号/按周缓存。
 * 所有方法由 ViewModel 放到 IO 调度器执行，这里不碰 UI。
 */
class AppRepository {

    private val client = AicClient()
    private val sessionStore = SessionStore()
    private val accountStore = AccountStore()
    private val cache = TimetableCache()

    /** 切周 postback 依赖共享 viewstate，手动切周和后台补缓存必须串行 */
    private val timetableLock = Any()
    private var sessionGeneration = 0

    @Volatile private var jar: CookieJar? = null
    @Volatile private var loginPage: AicClient.LoginPage? = null
    @Volatile private var timetablePage: TimetablePage? = null
    @Volatile private var currentAccountId: String = accountStore.currentAccountId()
    @Volatile private var cached: CachedSchedule? = cache.load(currentAccountId)

    fun cachedSchedule(): CachedSchedule? = cached

    fun cachedTimetable(week: String): Timetable? = cached?.weeks?.get(week)

    fun cachedWeekCount(): Int = cached?.weeks?.size ?: 0

    fun dataDirectory(): String = DesktopPaths.root.toString()

    fun hasSession(): Boolean {
        if (jar == null) jar = sessionStore.load()
        return jar != null
    }

    fun currentAccountId(): String = currentAccountId

    fun savedAccounts(): List<SavedAccount> = accountStore.accounts()

    fun updateAlias(studentId: String, alias: String) {
        accountStore.updateAlias(studentId, alias)
    }

    /** 每次换验证码都必须换一个新的 CookieJar，否则图不会变。 */
    fun newLoginPage(): CaptchaPage {
        val page = client.openLoginPage()
        loginPage = page
        val dataUrl = when {
            page.captchaDataUrl.isNotBlank() -> page.captchaDataUrl
            page.captchaUrl.isNotBlank() -> {
                val bytes = client.loadCaptchaImage(page)
                if (bytes == null || bytes.isEmpty()) {
                    ""
                } else {
                    "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes)
                }
            }
            else -> ""
        }
        return CaptchaPage(page, dataUrl)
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

            val timetable = client.fetchTimetablePage(newJar)
            timetablePage = timetable
            mergeSchoolPage(timetable.timetable)
            timetable
        }

    /** 重新 GET 课表页，拿到学校当前周；刷新/启动时用。 */
    fun refreshSchoolWeek(): TimetablePage = synchronized(timetableLock) {
        val current = jar ?: sessionStore.load()
            ?: throw AicClient.SessionExpiredException("登录已过期，请重新登录")
        try {
            val page = client.fetchTimetablePage(current)
            jar = current
            timetablePage = page
            mergeSchoolPage(page.timetable)
            page
        } catch (e: AicClient.SessionExpiredException) {
            clearSession()
            throw e
        }
    }

    /** 切周：用上一页的 viewstate 回发；成功后必须换成新页面的状态。 */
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
        val next = client.switchWeek(current, page, week)
        jar = current
        timetablePage = next
        mergeWeekPage(next.timetable)
        return next
    }

    /**
     * 静默补齐整个学期：当前周 → 前一周 → 后一周 → 之后所有周 → 之前所有周。
     * 已缓存的周跳过；每次只发一个请求，并与手动切周互斥。
     * 请求之间随机等待 1.5–3 秒，避免连续高频访问被学校服务器判定为异常；
     * 单周失败只记录并继续，不打断整轮。
     */
    fun prefetchSemester(
        accountId: String,
        currentWeek: String,
        shouldContinue: () -> Boolean
    ): PrefetchResult {
        if (currentWeek.isBlank()) {
            return PrefetchResult(emptyList(), emptyList(), cancelled = true)
        }

        val generation = synchronized(timetableLock) { sessionGeneration }
        val order = synchronized(timetableLock) {
            val options = timetablePage?.timetable?.weekOptions
                ?.takeIf { it.isNotEmpty() }
                ?: cached?.weekOptions.orEmpty()
            prefetchWeekOrder(currentWeek, options.map { it.value })
        }

        val succeeded = ArrayList<String>()
        val failed = ArrayList<String>()
        var cancelled = false

        try {
            for (week in order) {
                if (!shouldContinue()) {
                    cancelled = true
                    break
                }

                val step = try {
                    synchronized(timetableLock) {
                        when {
                            generation != sessionGeneration || currentAccountId != accountId ->
                                PrefetchStep.STOP
                            cached?.weeks?.containsKey(week) == true -> PrefetchStep.CACHED
                            else -> {
                                switchWeek(week)
                                PrefetchStep.FETCHED
                            }
                        }
                    }
                } catch (e: AicClient.SessionExpiredException) {
                    // 会话已经过期，继续抓只会全部失败，整轮停下
                    failed.add(week)
                    cancelled = true
                    System.err.println("预抓第 $week 周时会话过期，停止本轮：${e.message}")
                    break
                } catch (e: Exception) {
                    failed.add(week)
                    System.err.println("预抓第 $week 周失败，跳过继续：${e.message}")
                    // 失败请求也占一次访问，同样等一轮再请求下一周
                    val delayMs = prefetchDelayMs()
                    println("预抓第 $week 周失败，${delayMs}ms 后继续下一周")
                    Thread.sleep(delayMs)
                    continue
                }

                when (step) {
                    PrefetchStep.STOP -> {
                        cancelled = true
                        break
                    }
                    PrefetchStep.CACHED -> Unit
                    PrefetchStep.FETCHED -> {
                        succeeded.add(week)
                        val delayMs = prefetchDelayMs()
                        println("预抓第 $week 周完成，${delayMs}ms 后继续下一周")
                        Thread.sleep(delayMs)
                    }
                }
            }
        } finally {
            if (succeeded.isNotEmpty() && shouldContinue()) {
                synchronized(timetableLock) {
                    if (generation == sessionGeneration && currentAccountId == accountId) {
                        runCatching { switchWeek(currentWeek) }
                    }
                }
            }
        }

        println(
            "学期预抓结束：成功 ${succeeded.size} 周 $succeeded，" +
                "失败 ${failed.size} 周 $failed，提前中止=$cancelled"
        )
        return PrefetchResult(succeeded, failed, cancelled)
    }

    /** 只清当前账号的本地课表，不动登录状态。 */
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

    /** 移除账号时连它的本地课表一起清掉，不碰其他账号。 */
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
}

/** 两次预抓请求之间的等待：基准 1.5–2 秒 + 0–1 秒抖动，每轮重新取值。 */
internal fun prefetchDelayMs(random: Random = Random.Default): Long =
    random.nextLong(PREFETCH_INTERVAL_MIN_MS, PREFETCH_INTERVAL_MAX_MS + 1) +
        random.nextLong(0L, PREFETCH_JITTER_MS + 1)

private const val PREFETCH_INTERVAL_MIN_MS = 1500L
private const val PREFETCH_INTERVAL_MAX_MS = 2000L
private const val PREFETCH_JITTER_MS = 1000L

private enum class PrefetchStep { FETCHED, CACHED, STOP }

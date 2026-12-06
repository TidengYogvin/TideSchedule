package com.tideng.schedule.data

import android.content.Context
import com.tideng.schedule.core.AicClient
import com.tideng.schedule.core.CookieJar
import com.tideng.schedule.core.TimetablePage
import com.tideng.schedule.core.model.Timetable
import java.io.IOException

class LoginException(message: String) : IOException(message)

/**
 * 把 core 的同步网络调用、会话持久化、按周缓存串起来。
 * 所有方法都在 IO 线程调用；这里不碰 UI。
 */
class AppRepository(context: Context) {

    private val client = AicClient()
    private val sessionStore = SessionStore(context)
    private val cache = TimetableCache(context)

    private var jar: CookieJar? = null
    private var loginPage: AicClient.LoginPage? = null
    private var timetablePage: TimetablePage? = null
    private var cached: CachedSchedule? = cache.load()

    fun cachedSchedule(): CachedSchedule? = cached

    fun cachedTimetable(week: String): Timetable? = cached?.weeks?.get(week)

    fun hasSession(): Boolean {
        if (jar == null) jar = sessionStore.load()
        return jar != null
    }

    /** 每次换验证码都必须换一个新的 CookieJar，否则图不会变 */
    fun newLoginPage(): AicClient.LoginPage {
        val page = client.openLoginPage()
        loginPage = page
        return page
    }

    fun login(username: String, password: String, code: String): TimetablePage {
        val page = loginPage ?: throw LoginException("验证码还没加载好，请点图片重试")
        val result = client.login(page, username, password, code)
        if (!result.ok) {
            throw LoginException(result.message.ifBlank { "登录没成功，请检查学号、密码和验证码" })
        }

        val newJar = page.jar
        sessionStore.save(newJar)
        jar = newJar
        loginPage = null

        val tp = client.fetchTimetablePage(newJar)
        timetablePage = tp
        mergeSchoolPage(tp.timetable)
        return tp
    }

    /** 重新 GET 课表页，拿到学校当前周；刷新/启动时用 */
    fun refreshSchoolWeek(): TimetablePage {
        val current = jar ?: sessionStore.load()
            ?: throw AicClient.SessionExpiredException("登录已过期，请重新登录")
        try {
            val tp = client.fetchTimetablePage(current)
            jar = current
            timetablePage = tp
            mergeSchoolPage(tp.timetable)
            return tp
        } catch (e: AicClient.SessionExpiredException) {
            clearSession()
            throw e
        }
    }

    /** 切周：用上一页的 viewstate 回发；成功后必须换成新页面的状态 */
    fun switchWeek(week: String): TimetablePage {
        val current = jar ?: sessionStore.load()
            ?: throw AicClient.SessionExpiredException("登录已过期，请重新登录")
        try {
            val page = timetablePage ?: client.fetchTimetablePage(current).also {
                timetablePage = it
                mergeSchoolPage(it.timetable)
            }
            val tp = client.switchWeek(current, page, week)
            jar = current
            timetablePage = tp
            mergeWeekPage(tp.timetable)
            return tp
        } catch (e: AicClient.SessionExpiredException) {
            clearSession()
            throw e
        }
    }

    /** 只删本地课表文件；当前会话内存里的数据留着，界面不会突然空白 */
    fun clearCache() {
        cache.clear()
    }

    fun logout() {
        clearSession()
        timetablePage = null
        cached = null
        cache.clear()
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
            cache.save(snapshot)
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
            cache.save(snapshot)
        } catch (_: Exception) {
            // 缓存写失败不影响这次切周
        }
    }
}

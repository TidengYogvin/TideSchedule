package com.tideng.schedule

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tideng.schedule.core.AicClient
import com.tideng.schedule.core.TimetablePage
import com.tideng.schedule.core.model.Timetable
import com.tideng.schedule.data.AppRepository
import com.tideng.schedule.data.AppSettings
import com.tideng.schedule.data.ColumnMode
import com.tideng.schedule.data.LoginException
import com.tideng.schedule.data.SavedAccount
import com.tideng.schedule.data.SettingsStore
import com.tideng.schedule.data.ThemeMode
import com.tideng.schedule.data.UpdateChecker
import com.tideng.schedule.data.UpdatePrefs
import com.tideng.schedule.data.UpdateResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class Screen {
    Loading,
    Login,
    Timetable
}

data class UiState(
    val screen: Screen = Screen.Loading,
    val captchaDataUrl: String? = null,
    val captchaLoading: Boolean = false,
    val captchaError: String? = null,
    val loginLoading: Boolean = false,
    val loginError: String? = null,
    val timetable: Timetable? = null,
    val weekOptions: List<Timetable.Option> = emptyList(),
    val selectedWeek: String = "",
    val schoolWeek: String = "",
    val term: String = "",
    val scheduleLoading: Boolean = false,
    val scheduleError: String? = null,
    val sessionExpired: Boolean = false,
    val isFromCache: Boolean = false,
    val savedAt: Long = 0L,
    val settingsOpen: Boolean = false,
    val savedAccounts: List<SavedAccount> = emptyList(),
    val currentAccountId: String = ""
)

data class UpdateState(
    val checking: Boolean = false,
    val result: UpdateResult? = null
)

data class UpdateToastState(
    val visible: Boolean = false,
    val version: String = ""
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application)
    private val settingsStore = SettingsStore(application)
    private val updateChecker = UpdateChecker()
    private val updatePrefs = UpdatePrefs(application)
    private var prefetchJob: Job? = null

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateState())
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _updateToast = MutableStateFlow(UpdateToastState())
    val updateToast: StateFlow<UpdateToastState> = _updateToast.asStateFlow()

    private val _updateSheetOpen = MutableStateFlow(false)
    val updateSheetOpen: StateFlow<Boolean> = _updateSheetOpen.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        bootstrap()
        autoCheckUpdate()
    }

    private fun bootstrap() {
        val cached = repo.cachedSchedule()
        val hasSession = repo.hasSession()
        val accountId = repo.currentAccountId()
        val accounts = repo.savedAccounts()

        if (cached != null && (hasSession || accountId.isNotBlank())) {
            val week = cached.schoolWeek.ifBlank { cached.weeks.keys.firstOrNull() ?: "" }
            val tt = cached.weeks[week] ?: cached.weeks.values.firstOrNull()
            _state.value = UiState(
                screen = Screen.Timetable,
                timetable = tt,
                weekOptions = cached.weekOptions.ifEmpty { tt?.weekOptions ?: emptyList() },
                selectedWeek = week,
                schoolWeek = cached.schoolWeek.ifBlank { week },
                term = cached.term.ifBlank { tt?.term ?: "" },
                isFromCache = true,
                savedAt = cached.savedAt,
                savedAccounts = accounts,
                currentAccountId = accountId
            )
            if (hasSession) {
                refreshSchoolWeek()
            } else {
                _state.update { it.copy(sessionExpired = true) }
            }
        } else if (hasSession) {
            _state.value = UiState(
                screen = Screen.Loading,
                scheduleLoading = true,
                savedAccounts = accounts,
                currentAccountId = accountId
            )
            refreshSchoolWeek()
        } else {
            _state.value = UiState(
                screen = Screen.Login,
                savedAccounts = accounts,
                currentAccountId = ""
            )
            refreshCaptcha()
        }
    }

    fun refreshCaptcha() {
        if (_state.value.captchaLoading) return
        viewModelScope.launch {
            _state.update { it.copy(captchaLoading = true, captchaError = null, captchaDataUrl = null) }
            val result = withContext(Dispatchers.IO) { runCatching { repo.newLoginPage() } }
            result.onSuccess { page ->
                val dataUrl = page.captchaDataUrl
                _state.update {
                    it.copy(
                        captchaLoading = false,
                        captchaDataUrl = dataUrl.ifBlank { null },
                        captchaError = if (dataUrl.isBlank()) "取不到验证码，点图片重试" else null
                    )
                }
            }.onFailure { e ->
                logFailure(e)
                _state.update {
                    it.copy(captchaLoading = false, captchaError = friendly(e))
                }
            }
        }
    }

    fun login(username: String, password: String, captcha: String) {
        if (_state.value.loginLoading) return
        cancelPrefetch()
        val user = username.trim()
        val code = captcha.trim()
        if (user.isEmpty() || password.isEmpty() || code.isEmpty()) {
            _state.update { it.copy(loginError = "学号、密码、验证码都要填") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(loginLoading = true, loginError = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching { repo.login(user, password, code) }
            }
            result.onSuccess { page ->
                applyPage(page, resetSchoolWeek = true)
                _state.update {
                    it.copy(
                        screen = Screen.Timetable,
                        loginLoading = false,
                        loginError = null,
                        sessionExpired = false,
                        savedAccounts = repo.savedAccounts(),
                        currentAccountId = repo.currentAccountId()
                    )
                }
                _messages.tryEmit("课表已更新")
                startPrefetch()
            }.onFailure { e ->
                logFailure(e)
                _state.update { it.copy(loginLoading = false, loginError = friendly(e)) }
                // 失败后换一张验证码，省得用户自己再点一次
                refreshCaptcha()
            }
        }
    }

    fun selectWeek(week: String) {
        val current = _state.value
        if (week.isBlank() || week == current.selectedWeek || current.scheduleLoading) return

        val cached = repo.cachedTimetable(week)
        if (cached != null) {
            _state.update {
                it.copy(
                    timetable = cached,
                    selectedWeek = week,
                    scheduleError = null,
                    isFromCache = true
                )
            }
            return
        }
        switchWeekRemote(week)
    }

    fun refresh() {
        val current = _state.value
        if (current.scheduleLoading) return
        if (current.schoolWeek.isBlank() || current.selectedWeek == current.schoolWeek) {
            refreshSchoolWeek()
        } else {
            // 停在其他周时刷新当前查看的周，不强行跳回学校当前周
            switchWeekRemote(current.selectedWeek)
        }
    }

    fun backToCurrent() {
        if (_state.value.scheduleLoading) return
        refreshSchoolWeek()
    }

    fun showLogin() {
        cancelPrefetch()
        _state.update {
            it.copy(screen = Screen.Login, loginError = null, settingsOpen = false)
        }
        refreshCaptcha()
    }

    fun openSettings() {
        _state.update { it.copy(settingsOpen = true) }
    }

    fun closeSettings() {
        _state.update { it.copy(settingsOpen = false) }
    }

    fun clearCache() {
        cancelPrefetch()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.clearCache() }
            _messages.tryEmit("缓存已清除")
        }
    }

    fun switchAccount() {
        endSession("已退出当前账号，请选择要登录的账号")
    }

    fun logout() {
        endSession("已退出登录")
    }

    fun updateAlias(studentId: String, alias: String) {
        if (studentId.isBlank()) {
            _messages.tryEmit("当前账号信息还没记录，重新登录后可以添加备注")
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.updateAlias(studentId, alias) }
            _state.update { it.copy(savedAccounts = repo.savedAccounts()) }
            _messages.tryEmit(if (alias.isBlank()) "备注已清除" else "备注已保存")
        }
    }

    fun removeAccount(studentId: String) {
        viewModelScope.launch {
            val wasCurrent = _state.value.currentAccountId == studentId
            if (wasCurrent) cancelPrefetch()
            withContext(Dispatchers.IO) { repo.removeAccount(studentId) }
            if (wasCurrent) {
                _state.value = UiState(
                    screen = Screen.Login,
                    savedAccounts = repo.savedAccounts()
                )
                _messages.tryEmit("已移除账号")
                refreshCaptcha()
            } else {
                _state.update { it.copy(savedAccounts = repo.savedAccounts()) }
                _messages.tryEmit("已移除账号")
            }
        }
    }

    fun checkForUpdates() {
        if (_updateState.value.checking) return
        viewModelScope.launch {
            _updateState.value = UpdateState(checking = true)
            val result = withContext(Dispatchers.IO) {
                updateChecker.check(BuildConfig.VERSION_NAME)
            }
            _updateState.value = UpdateState(result = result)
        }
    }

    /** 首帧之后再静默检查；失败不打扰用户，已提醒过就不再请求。 */
    private fun autoCheckUpdate() {
        viewModelScope.launch {
            if (_updateState.value.result is UpdateResult.Available ||
                _updateToast.value.visible
            ) return@launch
            delay(500)
            val result = withContext(Dispatchers.IO) {
                updateChecker.check(BuildConfig.VERSION_NAME)
            }
            when (result) {
                is UpdateResult.Available -> {
                    _updateState.value = UpdateState(result = result)
                    if (updatePrefs.ignoredVersion() != result.info.latestVersion) {
                        _updateToast.value = UpdateToastState(
                            visible = true,
                            version = result.info.latestVersion
                        )
                    }
                }

                is UpdateResult.UpToDate -> _updateState.value = UpdateState(result = result)
                is UpdateResult.Failed -> Unit
            }
        }
    }

    fun dismissUpdateToast() {
        _updateToast.update { it.copy(visible = false) }
    }

    /** 「本次忽略此版本」：记下版本号，同一版本不再弹，直到出现更新的版本。 */
    fun ignoreUpdateVersion() {
        val version = _updateToast.value.version
        if (version.isNotBlank()) updatePrefs.ignoreVersion(version)
        _updateToast.value = UpdateToastState()
    }

    fun openUpdateSheet() {
        _updateSheetOpen.value = true
    }

    fun closeUpdateSheet() {
        _updateSheetOpen.value = false
        dismissUpdateResult()
    }

    fun dismissUpdateResult() {
        _updateState.update { it.copy(result = null) }
    }

    private fun endSession(message: String) {
        cancelPrefetch()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.logout() }
            _state.value = UiState(
                screen = Screen.Login,
                savedAccounts = repo.savedAccounts()
            )
            _messages.tryEmit(message)
            refreshCaptcha()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _settings.update { it.copy(themeMode = mode) }
        settingsStore.save(_settings.value)
    }

    fun setLiquidGlass(enabled: Boolean) {
        _settings.update { it.copy(liquidGlass = enabled) }
        settingsStore.save(_settings.value)
    }

    fun setColumnMode(mode: ColumnMode) {
        _settings.update { it.copy(columnMode = mode) }
        settingsStore.save(_settings.value)
    }

    private fun switchWeekRemote(week: String) {
        viewModelScope.launch {
            _state.update { it.copy(scheduleLoading = true, scheduleError = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching { repo.switchWeek(week) }
            }
            result.onSuccess { page ->
                applyPage(page, resetSchoolWeek = false)
            }.onFailure { e ->
                logFailure(e)
                val msg = friendly(e)
                if (_state.value.timetable == null) {
                    _state.update {
                        it.copy(
                            screen = Screen.Login,
                            scheduleLoading = false,
                            loginError = msg,
                            sessionExpired = true,
                            settingsOpen = false
                        )
                    }
                    refreshCaptcha()
                } else {
                    _state.update {
                        it.copy(
                            scheduleLoading = false,
                            scheduleError = msg,
                            sessionExpired = e is AicClient.SessionExpiredException
                        )
                    }
                }
            }
        }
    }

    private fun refreshSchoolWeek() {
        viewModelScope.launch {
            if (_state.value.timetable != null) {
                _state.update { it.copy(scheduleLoading = true, scheduleError = null) }
            } else {
                _state.update {
                    it.copy(
                        screen = Screen.Loading,
                        scheduleLoading = true,
                        scheduleError = null
                    )
                }
            }
            val result = withContext(Dispatchers.IO) {
                runCatching { repo.refreshSchoolWeek() }
            }
            result.onSuccess { page ->
                applyPage(page, resetSchoolWeek = true)
                _state.update { it.copy(screen = Screen.Timetable, isFromCache = false) }
                startPrefetch()
            }.onFailure { e ->
                logFailure(e)
                val msg = friendly(e)
                if (_state.value.timetable == null) {
                    _state.update {
                        it.copy(
                            screen = Screen.Login,
                            scheduleLoading = false,
                            loginError = msg,
                            sessionExpired = true,
                            settingsOpen = false
                        )
                    }
                    refreshCaptcha()
                } else {
                    _state.update {
                        it.copy(
                            screen = Screen.Timetable,
                            scheduleLoading = false,
                            scheduleError = msg,
                            sessionExpired = e is AicClient.SessionExpiredException
                        )
                    }
                }
            }
        }
    }

    private fun applyPage(page: TimetablePage, resetSchoolWeek: Boolean) {
        val tt = page.timetable ?: return
        val current = _state.value
        val schoolWeek = if (resetSchoolWeek || current.schoolWeek.isBlank()) {
            tt.week
        } else {
            current.schoolWeek
        }
        val selected = tt.week.ifBlank { page.weekSelectedValue }.ifBlank { current.selectedWeek }

        _state.update {
            it.copy(
                screen = Screen.Timetable,
                timetable = tt,
                weekOptions = tt.weekOptions.ifEmpty { it.weekOptions },
                selectedWeek = selected,
                schoolWeek = schoolWeek,
                term = tt.term.ifBlank { it.term },
                scheduleLoading = false,
                scheduleError = null,
                sessionExpired = false,
                isFromCache = false,
                savedAt = System.currentTimeMillis()
            )
        }
    }

    private fun startPrefetch() {
        prefetchJob?.cancel()
        val accountId = repo.currentAccountId()
        val currentWeek = _state.value.schoolWeek
        if (currentWeek.isBlank()) return
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repo.prefetchSemester(accountId, currentWeek) { isActive }
            }.onFailure { e ->
                if (e !is CancellationException) {
                    Log.w("Tide", "学期课表后台缓存中断", e)
                }
            }
        }
    }

    private fun cancelPrefetch() {
        prefetchJob?.cancel()
        prefetchJob = null
    }

    private fun friendly(e: Throwable): String {
        return when (e) {
            is UnknownHostException -> "网络不通，请检查网络后重试"
            is SocketTimeoutException -> "连接学校服务器超时，请稍后重试"
            is SSLException -> "和学校服务器的安全连接失败，请检查网络"
            is ConnectException -> "连不上学校服务器，请检查网络"
            is AicClient.SessionExpiredException -> e.message?.ifBlank { "登录已过期，请重新登录" }
                ?: "登录已过期，请重新登录"
            is LoginException -> e.message?.ifBlank { "登录没成功，请检查学号、密码和验证码" }
                ?: "登录没成功，请检查学号、密码和验证码"
            is IOException -> {
                val msg = e.message.orEmpty()
                when {
                    msg.contains("Connection reset", true) -> "连接被重置，请稍后重试"
                    msg.contains("failed to connect", true) -> "连不上学校服务器，请稍后重试"
                    msg.contains("timeout", true) -> "连接学校服务器超时，请稍后重试"
                    msg.isNotBlank() -> msg
                    else -> "网络请求失败，请稍后重试"
                }
            }
            else -> e.message?.ifBlank { "出了点问题，请稍后重试" } ?: "出了点问题，请稍后重试"
        }
    }

    private fun logFailure(e: Throwable) {
        Log.e("Tide", "请求失败", e)
    }
}

package com.tideng.schedule.desktop

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import com.tideng.schedule.desktop.data.ThemeMode
import com.tideng.schedule.desktop.ui.components.LiquidBackground
import com.tideng.schedule.desktop.ui.components.LoadingScreen
import com.tideng.schedule.desktop.ui.login.LoginScreen
import com.tideng.schedule.desktop.ui.settings.SettingsOverlay
import com.tideng.schedule.desktop.ui.theme.TideTheme
import com.tideng.schedule.desktop.ui.timetable.TimetableScreen

@Composable
fun TideDesktopApp() {
    val viewModel = remember { DesktopViewModel() }
    DisposableEffect(Unit) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.state.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    var settingsOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val backgroundBlur by animateDpAsState(
        targetValue = if (settingsOpen) 18.dp else 0.dp,
        animationSpec = tween(durationMillis = 260),
        label = "settings-background-blur"
    )

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    LaunchedEffect(state.screen) {
        if (state.screen != Screen.Timetable) settingsOpen = false
    }

    TideTheme(darkTheme = darkTheme, liquidGlass = settings.liquidGlass) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(backgroundBlur)
            ) {
                LiquidBackground(
                    enabled = settings.liquidGlass,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (state.screen) {
                            Screen.Loading -> LoadingScreen()

                            Screen.Login -> LoginScreen(
                                state = state,
                                onRefreshCaptcha = viewModel::refreshCaptcha,
                                onLogin = viewModel::login
                            )

                            Screen.Timetable -> TimetableScreen(
                                state = state,
                                onRefresh = viewModel::refresh,
                                onSelectWeek = viewModel::selectWeek,
                                onBackToCurrent = viewModel::backToCurrent,
                                onOpenSettings = { settingsOpen = true },
                                onRelogin = viewModel::showLogin,
                                onSwitchAccount = viewModel::switchAccount,
                                onRetry = viewModel::refresh
                            )
                        }
                    }
                }
            }

            if (settingsOpen) {
                SettingsOverlay(
                    settings = settings,
                    state = state,
                    updateState = updateState,
                    onClose = { settingsOpen = false },
                    onThemeModeChange = viewModel::setThemeMode,
                    onLiquidGlassChange = viewModel::setLiquidGlass,
                    onClearCache = viewModel::clearCache,
                    onUpdateAlias = viewModel::updateAlias,
                    onRemoveAccount = viewModel::removeAccount,
                    onSwitchAccount = {
                        settingsOpen = false
                        viewModel.switchAccount()
                    },
                    onLogout = {
                        settingsOpen = false
                        viewModel.logout()
                    },
                    onCheckUpdate = viewModel::checkForUpdates,
                    onDismissUpdate = viewModel::dismissUpdateResult
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
            )
        }
    }
}

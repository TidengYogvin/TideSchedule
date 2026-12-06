package com.tideng.schedule.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tideng.schedule.MainViewModel
import com.tideng.schedule.Screen
import com.tideng.schedule.ui.components.LiquidBackground
import com.tideng.schedule.ui.components.LoadingScreen
import com.tideng.schedule.ui.login.LoginScreen
import com.tideng.schedule.ui.settings.SettingsScreen
import com.tideng.schedule.ui.timetable.TimetableScreen

@Composable
fun TideApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val showSettings = state.settingsOpen && state.screen != Screen.Login

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = showSettings) {
        viewModel.closeSettings()
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LiquidBackground(
            enabled = settings.liquidGlass,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = showSettings,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(animationSpec = tween(280)) { it / 6 } +
                                    fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(200)) { -it / 12 } +
                                            fadeOut(tween(160)))
                        } else {
                            (slideInHorizontally(animationSpec = tween(280)) { -it / 12 } +
                                    fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(220)) { it / 6 } +
                                            fadeOut(tween(160)))
                        }
                    },
                    label = "settings-transition"
                ) { settingsVisible ->
                    if (settingsVisible) {
                        SettingsScreen(
                            settings = settings,
                            accounts = state.savedAccounts,
                            currentAccountId = state.currentAccountId,
                            updateState = updateState,
                            onBack = viewModel::closeSettings,
                            onThemeModeChange = viewModel::setThemeMode,
                            onLiquidGlassChange = viewModel::setLiquidGlass,
                            onClearCache = viewModel::clearCache,
                            onSwitchAccount = {
                                viewModel.closeSettings()
                                viewModel.switchAccount()
                            },
                            onLogout = {
                                viewModel.closeSettings()
                                viewModel.logout()
                            },
                            onUpdateAlias = viewModel::updateAlias,
                            onRemoveAccount = viewModel::removeAccount,
                            onCheckUpdate = viewModel::checkForUpdates,
                            onDismissUpdate = viewModel::dismissUpdateResult
                        )
                    } else {
                        when {
                            state.screen == Screen.Login -> LoginScreen(
                                state = state,
                                onRefreshCaptcha = viewModel::refreshCaptcha,
                                onLogin = viewModel::login
                            )

                            state.screen == Screen.Loading -> LoadingScreen()

                            else -> TimetableScreen(
                                state = state,
                                columnMode = settings.columnMode,
                                onColumnModeChange = viewModel::setColumnMode,
                                onRefresh = viewModel::refresh,
                                onSelectWeek = viewModel::selectWeek,
                                onBackToCurrent = viewModel::backToCurrent,
                                onOpenSettings = viewModel::openSettings,
                                onRelogin = viewModel::showLogin,
                                onRetry = viewModel::refresh
                            )
                        }
                    }
                }
            }
        }
    }
}

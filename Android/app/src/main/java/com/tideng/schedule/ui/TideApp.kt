package com.tideng.schedule.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tideng.schedule.MainViewModel
import com.tideng.schedule.Screen
import com.tideng.schedule.UpdateToastState
import com.tideng.schedule.ui.components.LiquidBackground
import com.tideng.schedule.ui.components.LoadingScreen
import com.tideng.schedule.ui.login.LoginScreen
import com.tideng.schedule.ui.settings.SettingsScreen
import com.tideng.schedule.ui.settings.UpdateSheet
import com.tideng.schedule.ui.timetable.TimetableScreen

@Composable
fun TideApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateToast by viewModel.updateToast.collectAsStateWithLifecycle()
    val updateSheetOpen by viewModel.updateSheetOpen.collectAsStateWithLifecycle()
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
                            onOpenUpdateSheet = viewModel::openUpdateSheet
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

                UpdateToastOverlay(
                    toast = updateToast,
                    onLater = viewModel::dismissUpdateToast,
                    onIgnore = viewModel::ignoreUpdateVersion,
                    onGo = {
                        viewModel.dismissUpdateToast()
                        viewModel.openUpdateSheet()
                    }
                )
            }
        }
    }

    if (updateSheetOpen) {
        UpdateSheet(
            state = updateState,
            onDismiss = viewModel::closeUpdateSheet,
            onRetry = viewModel::checkForUpdates
        )
    }
}

@Composable
private fun BoxScope.UpdateToastOverlay(
    toast: UpdateToastState,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    onGo: () -> Unit
) {
    AnimatedVisibility(
        visible = toast.visible,
        enter = slideInVertically(animationSpec = tween(320)) { it } + fadeIn(tween(240)),
        exit = slideOutVertically(animationSpec = tween(260)) { it } + fadeOut(tween(200)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 点击 toast 以外的区域直接关闭
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onLater
                    )
            )

            val remaining = remember { Animatable(1f) }
            LaunchedEffect(toast.visible) {
                if (!toast.visible) return@LaunchedEffect
                remaining.snapTo(1f)
                remaining.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 10_000, easing = LinearEasing)
                )
                onLater()
            }

            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.surface.copy(alpha = 0.98f),
                shadowElevation = 14.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "发现新版本 ${toast.version}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "更新日志已经备好，去看看这次更新了什么。",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onLater,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "关闭更新提示",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onIgnore) {
                            Text(
                                "本次忽略此版本",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onLater) {
                            Text("稍后", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = onGo,
                            shape = CircleShape
                        ) {
                            Text("前往", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(colors.primary.copy(alpha = 0.10f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(remaining.value)
                                .height(3.dp)
                                .background(colors.primary.copy(alpha = 0.55f))
                        )
                    }
                }
            }
        }
    }
}

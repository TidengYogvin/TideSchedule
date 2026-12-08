package com.tideng.schedule.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tideng.schedule.desktop.data.ThemeMode
import com.tideng.schedule.desktop.ui.components.LiquidBackground
import com.tideng.schedule.desktop.ui.components.LoadingScreen
import com.tideng.schedule.desktop.ui.login.LoginScreen
import com.tideng.schedule.desktop.ui.settings.SettingsOverlay
import com.tideng.schedule.desktop.ui.settings.SettingsPage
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
    val updateToast by viewModel.updateToast.collectAsState()
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsInitialPage by remember { mutableStateOf(SettingsPage.MAIN) }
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
                                onOpenSettings = {
                                    settingsInitialPage = SettingsPage.MAIN
                                    settingsOpen = true
                                },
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
                    initialPage = settingsInitialPage,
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

            AnimatedVisibility(
                visible = updateToast.visible,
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
                                onClick = viewModel::dismissUpdateToast
                            )
                    )
                    val remaining = remember { Animatable(1f) }
                    LaunchedEffect(updateToast.visible) {
                        if (!updateToast.visible) return@LaunchedEffect
                        remaining.snapTo(1f)
                        remaining.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 10_000, easing = LinearEasing)
                        )
                        viewModel.dismissUpdateToast()
                    }
                    UpdateToastCard(
                        version = updateToast.version,
                        remainingFraction = remaining.value,
                        onLater = viewModel::dismissUpdateToast,
                        onIgnore = viewModel::ignoreUpdateToast,
                        onGo = {
                            viewModel.dismissUpdateToast()
                            settingsInitialPage = SettingsPage.ABOUT
                            settingsOpen = true
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                    )
                }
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

@Composable
private fun UpdateToastCard(
    version: String,
    remainingFraction: Float,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .widthIn(max = 470.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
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
                        text = "发现新版本 $version",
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
                        .fillMaxWidth(remainingFraction)
                        .height(3.dp)
                        .background(colors.primary.copy(alpha = 0.55f))
                )
            }
        }
    }
}

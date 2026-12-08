package com.tideng.schedule.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tideng.schedule.BuildConfig
import com.tideng.schedule.UpdateState
import com.tideng.schedule.data.AppSettings
import com.tideng.schedule.data.SavedAccount
import com.tideng.schedule.data.ThemeMode
import com.tideng.schedule.data.maskStudentId
import com.tideng.schedule.ui.components.GlassSurface
import com.tideng.schedule.ui.components.PillSegmentedControl
import com.tideng.schedule.ui.components.SegmentOption

private enum class SettingsPage {
    MAIN,
    ACCOUNTS,
    ABOUT
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    accounts: List<SavedAccount>,
    currentAccountId: String,
    updateState: UpdateState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLiquidGlassChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onSwitchAccount: () -> Unit,
    onLogout: () -> Unit,
    onUpdateAlias: (String, String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var confirmSwitchAccount by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var showAlias by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    val mainScroll = rememberScrollState()

    BackHandler(enabled = page != SettingsPage.MAIN) {
        page = SettingsPage.MAIN
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != SettingsPage.MAIN
                val enter = slideInHorizontally(
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220))
                val exit = slideOutHorizontally(
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) { if (forward) -it / 8 else it / 8 } + fadeOut(tween(180))
                enter togetherWith exit
            },
            label = "settings-page"
        ) { currentPage ->
            when (currentPage) {
                SettingsPage.MAIN -> SettingsMain(
                    settings = settings,
                    accounts = accounts,
                    currentAccountId = currentAccountId,
                    updateState = updateState,
                    onBack = onBack,
                    onThemeModeChange = onThemeModeChange,
                    onLiquidGlassChange = onLiquidGlassChange,
                    onOpenAccounts = { page = SettingsPage.ACCOUNTS },
                    onOpenAbout = { page = SettingsPage.ABOUT },
                    onSwitchAccount = { confirmSwitchAccount = true },
                    onRequestLogout = { confirmLogout = true },
                    onRequestClearCache = { confirmClear = true },
                    onRequestEditAlias = { showAlias = true },
                    onOpenSchedule = { showSchedule = true },
                    onOpenFeedback = { showFeedback = true },
                    onCheckUpdate = {
                        onOpenUpdateSheet()
                        onCheckUpdate()
                    },
                    scrollState = mainScroll
                )

                SettingsPage.ACCOUNTS -> AccountsScreen(
                    accounts = accounts,
                    currentAccountId = currentAccountId,
                    onBack = { page = SettingsPage.MAIN },
                    onUpdateAlias = onUpdateAlias,
                    onRemoveAccount = onRemoveAccount,
                    onSwitchAccount = { confirmSwitchAccount = true }
                )

                SettingsPage.ABOUT -> AboutScreen(
                    checking = updateState.checking,
                    onBack = { page = SettingsPage.MAIN },
                    onCheckUpdate = {
                        onOpenUpdateSheet()
                        onCheckUpdate()
                    }
                )
            }
        }
    }

    if (showSchedule) {
        SchoolScheduleSheet(onDismiss = { showSchedule = false })
    }

    if (showFeedback) {
        FeedbackSheet(onDismiss = { showFeedback = false })
    }

    if (showAlias && currentAccountId.isNotBlank()) {
        val current = accounts.firstOrNull { it.studentId == currentAccountId }
        AliasDialog(
            initialAlias = current?.alias.orEmpty(),
            onDismiss = { showAlias = false },
            onSave = { alias -> onUpdateAlias(currentAccountId, alias) }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("清除课表缓存？") },
            text = { Text("只删除当前账号保存在本机的课表，登录状态和其他账号不受影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearCache()
                    }
                ) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("退出登录？") },
            text = { Text("会清除登录状态，但保留已保存账号和课表缓存。下次登录仍需要输入密码和验证码。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    }
                ) {
                    Text(
                        text = "退出登录",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("取消") }
            }
        )
    }

    if (confirmSwitchAccount) {
        AlertDialog(
            onDismissRequest = { confirmSwitchAccount = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("切换账号？") },
            text = { Text("会退出当前账号，回到登录页选择其他已保存账号。已保存的账号和课表缓存都会保留。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSwitchAccount = false
                        onSwitchAccount()
                    }
                ) {
                    Text("切换账号")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSwitchAccount = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingsMain(
    settings: AppSettings,
    accounts: List<SavedAccount>,
    currentAccountId: String,
    updateState: UpdateState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLiquidGlassChange: (Boolean) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenAbout: () -> Unit,
    onSwitchAccount: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestClearCache: () -> Unit,
    onRequestEditAlias: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenFeedback: () -> Unit,
    onCheckUpdate: () -> Unit,
    scrollState: ScrollState
) {
    val current = accounts.firstOrNull { it.studentId == currentAccountId }
    val hasAccount = currentAccountId.isNotBlank()
    val collapse by animateFloatAsState(
        targetValue = (scrollState.value / 72f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 650f),
        label = "settings-header-collapse"
    )
    val headerCollapse = collapse.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(112.dp))
            SectionTitle("账号")
        CurrentAccountCard(
            alias = current?.alias.orEmpty(),
            studentId = currentAccountId,
            onEditAlias = if (hasAccount) onRequestEditAlias else null
        )

        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.SwapHoriz,
                title = "切换账号",
                description = "退出当前登录，选择其他已保存账号",
                onClick = onSwitchAccount
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.People,
                title = "账号管理",
                description = "修改备注、移除账号和对应缓存",
                onClick = onOpenAccounts
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.AutoMirrored.Outlined.ExitToApp,
                title = "退出登录",
                description = "清除登录状态，保留账号和课表缓存",
                danger = true,
                onClick = onRequestLogout
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("外观")
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "主题",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                val themeOptions = remember {
                    listOf(
                        SegmentOption(ThemeMode.LIGHT, "浅色"),
                        SegmentOption(ThemeMode.DARK, "深色"),
                        SegmentOption(ThemeMode.SYSTEM, "跟随系统")
                    )
                }
                PillSegmentedControl(
                    options = themeOptions,
                    selected = settings.themeMode,
                    onSelect = onThemeModeChange,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "默认跟随系统",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "液态玻璃",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "半透明玻璃、边缘高光和流动背景",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = settings.liquidGlass,
                        onCheckedChange = onLiquidGlassChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("学校")
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.Schedule,
                title = "作息时间表",
                description = "上课、课间操和归寝时间",
                onClick = onOpenSchedule
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("数据")
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.DeleteOutline,
                title = "清除课表缓存",
                description = "只删除当前账号的本地课表",
                onClick = onRequestClearCache
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("反馈")
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.Email,
                title = "反馈与建议",
                description = "Bug、建议、新功能都可以告诉我们",
                onClick = onOpenFeedback
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("关于")
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.CloudDownload,
                title = "检查更新",
                description = if (updateState.checking) {
                    "正在连接 GitHub…"
                } else {
                    "当前版本 ${BuildConfig.VERSION_NAME}"
                },
                trailing = if (updateState.checking) {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    null
                },
                onClick = onCheckUpdate
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.Info,
                title = "关于潮汐",
                description = "版本、开源地址和隐私说明",
                onClick = onOpenAbout
            )
        }

        Spacer(Modifier.height(32.dp))
        Text(
            text = "潮汐 ${BuildConfig.VERSION_NAME} · 湖北国土资源职业学院",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        }

        SettingsStickyTopBar(
            collapse = headerCollapse,
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SettingsStickyTopBar(
    collapse: Float,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val c = collapse.coerceIn(0f, 1f)
    val headerHeight = (96f - 38f * c).dp
    val titleSize = (28f - 7f * c).sp
    val titleLine = (34f - 6f * c).sp
    val subtitleAlpha = 1f - c
    val glassAlpha = 0.46f * c
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .shadow(
                elevation = (10f * c).dp,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                ambientColor = colors.primary.copy(alpha = 0.20f * c),
                spotColor = colors.primary.copy(alpha = 0.22f * c)
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.surface.copy(alpha = glassAlpha),
                        colors.background.copy(alpha = glassAlpha * 0.62f)
                    )
                )
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        val scale = 1f - 0.10f * c
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "设置",
                    fontSize = titleSize,
                    lineHeight = titleLine,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1
                )
                if (subtitleAlpha > 0.02f) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "外观、账号与关于",
                        modifier = Modifier.alpha(subtitleAlpha),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant.copy(alpha = 0.55f * c))
        )
    }
}

@Composable
private fun CurrentAccountCard(
    alias: String,
    studentId: String,
    onEditAlias: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountAvatar(
                name = alias.ifBlank { if (studentId.isNotBlank()) "账" else "潮" },
                size = 48.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (studentId.isBlank()) {
                        "当前账号"
                    } else {
                        alias.ifBlank { "未命名账号" }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (studentId.isBlank()) {
                        "登录后会自动记录账号，下次可直接选择"
                    } else {
                        maskStudentId(studentId)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (onEditAlias != null) {
                IconButton(
                    onClick = onEditAlias,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "修改备注",
                        tint = colors.primary
                    )
                }
            }
        }
    }
}

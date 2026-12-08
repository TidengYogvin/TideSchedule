package com.tideng.schedule.desktop.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tideng.schedule.core.ProjectLinks
import com.tideng.schedule.desktop.ui.components.ScheduleTable
import com.tideng.schedule.core.TimetableTerms
import com.tideng.schedule.desktop.BuildInfo
import com.tideng.schedule.desktop.UiState
import com.tideng.schedule.desktop.data.AppSettings
import com.tideng.schedule.desktop.data.SavedAccount
import com.tideng.schedule.desktop.data.ThemeMode
import com.tideng.schedule.desktop.data.UpdateResult
import com.tideng.schedule.desktop.data.UpdateState
import com.tideng.schedule.desktop.data.maskStudentId
import com.tideng.schedule.desktop.platform.DesktopActions
import com.tideng.schedule.desktop.ui.components.BrandMark
import com.tideng.schedule.desktop.ui.components.GlassInset
import com.tideng.schedule.desktop.ui.components.GlassSurface
import com.tideng.schedule.desktop.ui.components.PillSegmentedControl
import com.tideng.schedule.desktop.ui.components.SegmentOption
import kotlinx.coroutines.delay
import java.net.URLEncoder

enum class SettingsPage {
    MAIN,
    FEEDBACK,
    ABOUT,
    SCHEDULE
}

private enum class FeedbackCategory(val label: String) {
    BUG("Bug"),
    SUGGESTION("建议"),
    FEATURE("新功能")
}

@Composable
fun SettingsOverlay(
    settings: AppSettings,
    state: UiState,
    updateState: UpdateState,
    initialPage: SettingsPage = SettingsPage.MAIN,
    onClose: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLiquidGlassChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onUpdateAlias: (String, String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onSwitchAccount: () -> Unit,
    onLogout: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDismissUpdate: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val account = state.savedAccounts.firstOrNull { it.studentId == state.currentAccountId }
    var page by remember { mutableStateOf(initialPage) }
    var alias by remember(state.currentAccountId, account?.alias) {
        mutableStateOf(account?.alias.orEmpty())
    }
    var confirmRemove by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val settingsScroll = rememberScrollState()
    var mainScroll by remember { mutableStateOf(0) }
    val collapse by animateFloatAsState(
        targetValue = (settingsScroll.value / 72f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 650f),
        label = "settings-header-collapse"
    )

    LaunchedEffect(page) {
        if (page == SettingsPage.MAIN) {
            // 返回设置主页时恢复离开前的位置，不要跳回顶部
            settingsScroll.scrollTo(mainScroll)
        } else {
            mainScroll = settingsScroll.value
            settingsScroll.scrollTo(0)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .heightIn(max = maxHeight - 48.dp)
                .padding(24.dp),
            shape = MaterialTheme.shapes.large,
            shadow = false
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(settingsScroll)
                        .padding(start = 26.dp, end = 26.dp, bottom = 26.dp)
                ) {
                    Spacer(Modifier.height(114.dp))

                    AnimatedContent(
                        targetState = page,
                        transitionSpec = {
                            val forward = targetState != SettingsPage.MAIN
                            val enter = slideInHorizontally(
                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                            ) { if (forward) it / 4 else -it / 4 } +
                                    fadeIn(tween(240, easing = FastOutSlowInEasing))
                            val exit = slideOutHorizontally(
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            ) { if (forward) -it / 8 else it / 8 } +
                                    fadeOut(tween(200))
                            enter togetherWith exit
                        },
                        label = "settings-page"
                    ) { currentPage ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            when (currentPage) {
                        SettingsPage.MAIN -> {
                            Spacer(Modifier.height(2.dp))
                            SettingsSection(title = "外观", tintedCard = true) {
                                Text(
                                    text = "主题",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                PillSegmentedControl(
                                    options = listOf(
                                        SegmentOption(ThemeMode.SYSTEM, "跟随系统"),
                                        SegmentOption(ThemeMode.LIGHT, "浅色"),
                                        SegmentOption(ThemeMode.DARK, "深色")
                                    ),
                                    selected = settings.themeMode,
                                    onSelect = onThemeModeChange,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.outlineVariant.copy(alpha = 0.55f)
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "液态玻璃",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = "半透明卡片、鼠标跟随高光和流动背景；关闭后更省性能。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Switch(
                                        checked = settings.liquidGlass,
                                        onCheckedChange = onLiquidGlassChange
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            SettingsSection(title = "账号", tintedCard = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(colors.primary.copy(alpha = 0.12f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = colors.primary
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = account?.displayName ?: "当前账号",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = state.currentAccountId
                                                .takeIf { it.isNotBlank() }
                                                ?.let(::maskStudentId)
                                                ?: "未登录",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                                if (state.currentAccountId.isNotBlank()) {
                                    Spacer(Modifier.height(14.dp))
                                    OutlinedTextField(
                                        value = alias,
                                        onValueChange = { alias = it.take(24) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("备注名") },
                                        placeholder = { Text("例如：我的账号") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onUpdateAlias(state.currentAccountId, alias.trim())
                                            },
                                            shape = CircleShape
                                        ) {
                                            Text("保存备注")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                alias = ""
                                                onUpdateAlias(state.currentAccountId, "")
                                            },
                                            shape = CircleShape
                                        ) {
                                            Text("清除")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onSwitchAccount, shape = CircleShape) {
                                        Text("切换账号")
                                    }
                                    OutlinedButton(onClick = onLogout, shape = CircleShape) {
                                        Text("退出登录")
                                    }
                                }
                                if (state.currentAccountId.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    TextButton(
                                        onClick = { confirmRemove = !confirmRemove },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = colors.error
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("移除这个账号")
                                    }
                                    AnimatedVisibility(
                                        visible = confirmRemove,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut()
                                    ) {
                                        ConfirmRow(
                                            message = "移除后会同时删除这个账号的本机课表缓存，确定吗？",
                                            confirmText = "移除",
                                            error = true,
                                            onConfirm = {
                                                confirmRemove = false
                                                onRemoveAccount(state.currentAccountId)
                                            },
                                            onCancel = { confirmRemove = false }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            SettingsSection(
                                title = "学校",
                                shape = CircleShape,
                                capsuleShadow = true
                            ) {
                                SettingsNavRow(
                                    icon = Icons.Outlined.Schedule,
                                    title = "作息时间表",
                                    description = "上课、课间操、归寝和坐班时间",
                                    onClick = { page = SettingsPage.SCHEDULE }
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                            SettingsSection(title = "数据", tintedCard = true) {
                                Text(
                                    text = "已缓存 ${state.cacheWeeks} 周课表。缓存目录：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.small,
                                    color = colors.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = state.dataDirectory.ifBlank { "未知目录" },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                if (!confirmClear) {
                                    OutlinedButton(
                                        onClick = { confirmClear = true },
                                        shape = CircleShape
                                    ) {
                                        Text("清除当前账号缓存")
                                    }
                                } else {
                                    ConfirmRow(
                                        message = "清除后需要重新连接学校 AIC 才能补齐课表，确定吗？",
                                        confirmText = "清除",
                                        error = true,
                                        onConfirm = {
                                            confirmClear = false
                                            onClearCache()
                                        },
                                        onCancel = { confirmClear = false }
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            SettingsSection(
                                title = "反馈",
                                shape = CircleShape,
                                capsuleShadow = true
                            ) {
                                SettingsNavRow(
                                    icon = Icons.Outlined.Email,
                                    title = "反馈与建议",
                                    description = "金数据问卷、GitHub Issue、邮箱",
                                    onClick = { page = SettingsPage.FEEDBACK }
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                            SettingsSection(
                                title = "关于",
                                shape = CircleShape,
                                capsuleShadow = true
                            ) {
                                SettingsNavRow(
                                    icon = Icons.Outlined.Info,
                                    title = "关于潮汐",
                                    description = "版本 ${BuildInfo.VERSION}、链接和检查更新",
                                    onClick = { page = SettingsPage.ABOUT }
                                )
                            }

                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = "设置会立即保存到本机。",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        SettingsPage.FEEDBACK -> FeedbackPage()
                        SettingsPage.ABOUT -> AboutPage(
                            updateState = updateState,
                            onCheckUpdate = onCheckUpdate,
                            onDismissUpdate = onDismissUpdate
                        )
                        SettingsPage.SCHEDULE -> SchedulePage()
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }

                SettingsHeader(
                    page = page,
                    collapse = collapse,
                    onBack = { page = SettingsPage.MAIN },
                    onClose = onClose,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(settingsScroll),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 12.dp, horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsHeader(
    page: SettingsPage,
    collapse: Float,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val c = collapse.coerceIn(0f, 1f)
    val headerHeight = (96f - 38f * c).dp
    val titleSize = (28f - 7f * c).sp
    val titleLine = (34f - 6f * c).sp
    val subtitleAlpha = 1f - c
    val glassAlpha = 0.46f * c
    val title = when (page) {
        SettingsPage.MAIN -> "设置"
        SettingsPage.FEEDBACK -> "反馈与建议"
        SettingsPage.ABOUT -> "关于潮汐"
        SettingsPage.SCHEDULE -> "作息时间表"
    }
    val subtitle = when (page) {
        SettingsPage.MAIN -> "外观、账号、数据与关于"
        SettingsPage.FEEDBACK -> "金数据、GitHub 和邮箱都在这里"
        SettingsPage.ABOUT -> "版本、链接和检查更新"
        SettingsPage.SCHEDULE -> "湖北国土资源职业学院"
    }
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
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (page != SettingsPage.MAIN) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "返回设置",
                        tint = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = titleSize,
                    lineHeight = titleLine,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1
                )
                if (subtitleAlpha > 0.02f) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        modifier = Modifier.alpha(subtitleAlpha),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        val scale = 1f - 0.14f * c
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭设置",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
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
private fun FeedbackPage() {
    val colors = MaterialTheme.colorScheme
    var category by remember { mutableStateOf(FeedbackCategory.BUG) }
    var showTerms by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var linkCopied by remember { mutableStateOf(false) }
    LaunchedEffect(linkCopied) {
        if (linkCopied) {
            delay(2200)
            linkCopied = false
        }
    }
    val diagnostic = "潮汐 ${BuildInfo.VERSION} | ${DesktopActions.osDescription()}"
    val formUrl = remember(diagnostic) {
        ProjectLinks.JINSHUJU_FORM_URL +
                "?x_field_1=" + URLEncoder.encode(diagnostic, "UTF-8")
    }
    val subject = "[潮汐反馈][${category.label}][Windows]"
    val body = """
        反馈类型：${category.label}

        请在这里描述你遇到的问题或建议：


        ---
        潮汐 Windows 版本：${BuildInfo.VERSION}
        系统：${DesktopActions.osDescription()}
    """.trimIndent()
    val issueUrl = remember(subject, body) {
        ProjectLinks.ISSUES_URL +
                "?title=" + URLEncoder.encode(subject, "UTF-8") +
                "&body=" + URLEncoder.encode(body, "UTF-8")
    }

    Text(
        text = "遇到问题、想要新功能，都可以告诉我们。Windows 端会尽量复用 Android 的反馈渠道。",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    Text(
        text = "反馈类型",
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    PillSegmentedControl(
        options = listOf(
            SegmentOption(FeedbackCategory.BUG, "Bug"),
            SegmentOption(FeedbackCategory.SUGGESTION, "建议"),
            SegmentOption(FeedbackCategory.FEATURE, "新功能")
        ),
        selected = category,
        onSelect = { category = it },
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(Modifier.height(20.dp))
    SettingsSection(title = "金数据问卷", tintedCard = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "选类型 + 一句话",
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = colors.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "低门槛",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "不用邮箱或 GitHub，选个类型、写一句话就行；版本和系统会自动带上。Windows 上直接用浏览器填写。",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (DesktopActions.openUrl(formUrl)) {
                    notice = "已打开浏览器，请填写问卷"
                } else {
                    notice = "浏览器打开失败，可以复制下方问卷链接"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Outlined.OpenInBrowser,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("用浏览器填写")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                DesktopActions.copyText(formUrl)
                linkCopied = true
                notice = "问卷链接已复制"
            },
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(if (linkCopied) "链接已复制，去浏览器粘贴" else "复制问卷链接")
        }
    }

    Spacer(Modifier.height(14.dp))
    SettingsSection(title = "GitHub 与邮箱", tintedCard = true) {
        OutlinedButton(
            onClick = {
                if (DesktopActions.openUrl(issueUrl)) {
                    notice = "已打开 GitHub Issue 页面"
                } else {
                    notice = "浏览器打开失败，请稍后再试"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Outlined.Code,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("在 GitHub 提 Issue")
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    DesktopActions.copyText(ProjectLinks.FEEDBACK_EMAIL)
                    notice = "邮箱地址已复制"
                },
                modifier = Modifier.weight(1f),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("复制邮箱", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = {
                    DesktopActions.copyText(ProjectLinks.FEEDBACK_EMAIL)
                    DesktopActions.openUrl(ProjectLinks.QQ_MAIL_URL)
                    notice = "邮箱地址已复制，并打开网页版 QQ 邮箱"
                },
                modifier = Modifier.weight(1f),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("网页 QQ 邮箱", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "邮件反馈 · ${ProjectLinks.FEEDBACK_EMAIL}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "诊断信息：$diagnostic",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = {
                DesktopActions.copyText(diagnostic)
                notice = "诊断信息已复制"
            }
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("复制诊断信息", style = MaterialTheme.typography.labelMedium)
        }
    }

    Spacer(Modifier.height(14.dp))
    SettingsSection(title = "反馈用词", tintedCard = true) {
        Text(
            text = "用下面这套叫法描述，定位会更快。",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = { showTerms = !showTerms }) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (showTerms) "收起反馈用词" else "看看反馈用词",
                style = MaterialTheme.typography.labelMedium
            )
        }
        AnimatedVisibility(
            visible = showTerms,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut()
        ) {
            Column {
                for (term in TimetableTerms.TERMS) {
                    Row(
                        modifier = Modifier.padding(vertical = 3.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = term.term,
                            modifier = Modifier.width(76.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = term.description,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        notice?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary
            )
        }
    }
}

@Composable
private fun AboutPage(
    updateState: UpdateState,
    onCheckUpdate: () -> Unit,
    onDismissUpdate: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var copiedPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(copiedPrompt) {
        if (copiedPrompt) {
            delay(2200)
            copiedPrompt = false
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        BrandMark(size = 58.dp, glow = false)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = "潮汐 TideSchedule",
                style = MaterialTheme.typography.titleLarge,
                color = colors.primary
            )
            Text(
                text = "湖北国土资源职业学院 · 课表",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.weight(1f))
        Surface(shape = CircleShape, color = colors.primaryContainer) {
            Text(
                text = "Windows ${BuildInfo.VERSION}",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPrimaryContainer
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    SettingsSection(title = "检查更新", tintedCard = true) {
        UpdateStatusCard(updateState = updateState, onCheckUpdate = onCheckUpdate)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onCheckUpdate,
                enabled = !updateState.checking,
                shape = CircleShape
            ) {
                if (updateState.checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = colors.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(if (updateState.checking) "正在检查…" else "检查更新")
            }
            OutlinedButton(
                onClick = { DesktopActions.openUrl(ProjectLinks.RELEASES_URL) },
                shape = CircleShape
            ) {
                Text("打开 Releases")
            }
        }
        val available = updateState.result as? UpdateResult.Available
        if (available != null) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { DesktopActions.openUrl(available.info.downloadUrl) },
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.DesktopWindows,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("下载 Windows ${available.info.latestVersion}")
            }
        }
        if (available != null && available.info.notes.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            UpdateNotesAccordion(notes = available.info.notes)
        }
        if (updateState.result is UpdateResult.Failed) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismissUpdate) {
                Text("清除错误提示", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    SettingsSection(title = "让豆包帮忙", tintedCard = true) {
        Text(
            text = "如果 GitHub 打不开，复制下面这段话发给豆包，它会按仓库地址和文件名帮你找 Windows 安装包。",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "这段话里只有仓库地址和文件名，不会带上你的学号和密码。",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary.copy(alpha = 0.88f)
        )
        Spacer(Modifier.height(10.dp))
        PromptBlock(
            prompt = ProjectLinks.WINDOWS_UPDATE_PROMPT,
            copied = copiedPrompt,
            onCopy = {
                DesktopActions.copyText(ProjectLinks.WINDOWS_UPDATE_PROMPT)
                copiedPrompt = true
            }
        )
    }

    Spacer(Modifier.height(16.dp))
    SettingsSection(title = "链接", capsuleShadow = true) {
        LinkRow(
            icon = Icons.Outlined.Code,
            title = "GitHub 仓库",
            description = "查看源码和提交记录",
            onClick = { DesktopActions.openUrl(ProjectLinks.REPOSITORY_URL) }
        )
        Spacer(Modifier.height(8.dp))
        LinkRow(
            icon = Icons.Outlined.CloudDownload,
            title = "Releases",
            description = "Android APK 和 Windows 安装包在同一个发布页",
            onClick = { DesktopActions.openUrl(ProjectLinks.RELEASES_URL) }
        )
        Spacer(Modifier.height(8.dp))
        LinkRow(
            icon = Icons.Outlined.Email,
            title = "反馈邮箱",
            description = ProjectLinks.FEEDBACK_EMAIL,
            onClick = {
                DesktopActions.copyText(ProjectLinks.FEEDBACK_EMAIL)
                DesktopActions.openUrl(ProjectLinks.QQ_MAIL_URL)
            }
        )
    }

    Spacer(Modifier.height(16.dp))
    SettingsSection(title = "隐私", tintedCard = true) {
        Text(
            text = "不保存密码。本机只保存学号、备注、登录会话和课表缓存；学号在界面上会打码显示。Windows 与 Android 的账号和课表不跨平台同步。",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(16.dp))
    Text(
        text = "Android 版与 Windows 版使用独立版本号；本仓库暂未添加开源许可证，如需复用代码请先联系作者。",
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun UpdateStatusCard(updateState: UpdateState, onCheckUpdate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val result = updateState.result
    val (icon, title, subtitle, error) = when {
        updateState.checking -> UpdateVisual(
            Icons.Outlined.CloudDownload,
            "正在看看有没有 Windows 新版本…",
            "马上就好。",
            false
        )

        result is UpdateResult.Available -> UpdateVisual(
            Icons.Outlined.CloudDownload,
            "Windows 有新版本 ${result.info.latestVersion}",
            "可以从 GitHub 下载，也可以让豆包帮忙。",
            false
        )

        result is UpdateResult.UpToDate -> UpdateVisual(
            Icons.Outlined.CheckCircle,
            "已经是最新版本",
            "当前 Windows 版本 ${BuildInfo.VERSION}，不用再更新。",
            false
        )

        result is UpdateResult.Failed -> {
            val noAsset = result.message.contains("Windows 安装包")
            UpdateVisual(
                Icons.Outlined.CloudOff,
                if (noAsset) "这次没有找到 Windows 安装包" else "这次没能连上 GitHub",
                if (noAsset) {
                    "可以稍后再试，或者直接打开 Releases 查看。"
                } else {
                    "可以再试一次，或者直接用下面的豆包提示词。"
                },
                true
            )
        }

        else -> UpdateVisual(
            Icons.Outlined.CloudDownload,
            "当前 Windows 版本 ${BuildInfo.VERSION}",
            "点下面的按钮检查更新。",
            false
        )
    }

    val background = if (error) colors.errorContainer else colors.primary.copy(alpha = 0.09f)
    val tint = if (error) colors.error else colors.primary
    val foreground = if (error) colors.onErrorContainer else colors.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(tint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (updateState.checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        strokeWidth = 2.dp,
                        color = tint
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = tint
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = foreground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = foreground.copy(alpha = 0.76f)
                )
            }
        }
    }
    if (result is UpdateResult.Failed) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = result.message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = colors.error
            )
            TextButton(onClick = onCheckUpdate) {
                Text("再试一次", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private data class UpdateVisual(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val error: Boolean
)

@Composable
private fun SchedulePage() {
    ScheduleTable()
}

@Composable
private fun PromptBlock(
    prompt: String,
    copied: Boolean,
    onCopy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F1B26), MaterialTheme.shapes.small)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF7FB7E8), CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Windows 下载提示词",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9FC5E8)
                )
            }
            TextButton(
                onClick = onCopy,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = if (copied) "已复制" else "复制提示词",
                    modifier = Modifier.size(16.dp),
                    tint = if (copied) Color(0xFF8FE3B0) else Color(0xFFB9D7F2)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (copied) "已复制" else "复制",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (copied) Color(0xFF8FE3B0) else Color(0xFFB9D7F2)
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.08f)
        )
        SelectionContainer {
            Text(
                text = prompt,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Color(0xFFDCEBFA)
            )
        }
    }
}

// 先快后慢；箭头与内容使用同一条曲线、同一个时长
private val AccordionEasing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)

@Composable
private fun UpdateNotesAccordion(notes: String) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val arrowAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 300, easing = AccordionEasing),
        label = "update-notes-arrow"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.primary.copy(alpha = 0.07f)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Article,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "新版本更新日志",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "收起更新日志" else "展开更新日志",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(19.dp)
                        .rotate(arrowAngle)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 300, easing = AccordionEasing),
                    expandFrom = Alignment.Top
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 300, easing = AccordionEasing)
                ),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 300, easing = AccordionEasing),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 300, easing = AccordionEasing)
                )
            ) {
                SelectionContainer {
                    Text(
                        text = notes.trim(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    shape: Shape = MaterialTheme.shapes.medium,
    capsuleShadow: Boolean = false,
    tintedCard: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    if (capsuleShadow) {
        content()
    } else if (tintedCard) {
        val cardShape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = colors.primary.copy(alpha = 0.14f),
                    spotColor = colors.primary.copy(alpha = 0.18f)
                )
                .clip(cardShape)
                .background(colors.primary.copy(alpha = 0.07f), cardShape)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    } else {
        GlassInset(
            modifier = Modifier.fillMaxWidth(),
            shape = shape
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

/** 胶囊状浅阴影底：常态淡蓝胶囊衬底，悬停加深并抬高，形状始终贴合胶囊。 */
@Composable
private fun Modifier.capsuleRowSurface(): Modifier {
    val colors = MaterialTheme.colorScheme
    var hovered by remember { mutableStateOf(false) }
    val fill by animateColorAsState(
        targetValue = colors.primary.copy(alpha = if (hovered) 0.13f else 0.07f),
        animationSpec = tween(durationMillis = 180),
        label = "capsule-row-fill"
    )
    val elevation by animateDpAsState(
        targetValue = if (hovered) 10.dp else 6.dp,
        animationSpec = tween(durationMillis = 180),
        label = "capsule-row-elevation"
    )
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    when (awaitPointerEvent().type) {
                        PointerEventType.Enter -> hovered = true
                        PointerEventType.Exit -> hovered = false
                        else -> Unit
                    }
                }
            }
        }
        .shadow(
            elevation = elevation,
            shape = CircleShape,
            ambientColor = colors.primary.copy(alpha = 0.14f),
            spotColor = colors.primary.copy(alpha = 0.18f)
        )
        .clip(CircleShape)
        .background(fill, CircleShape)
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .capsuleRowSurface()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(colors.primary.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = colors.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .capsuleRowSurface()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.primary
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun ConfirmRow(
    message: String,
    confirmText: String,
    error: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (error) colors.errorContainer else colors.primaryContainer
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (error) colors.onErrorContainer else colors.onPrimaryContainer
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("取消")
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onConfirm,
                    shape = CircleShape,
                    colors = if (error) {
                        ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(confirmText)
                }
            }
        }
    }
}

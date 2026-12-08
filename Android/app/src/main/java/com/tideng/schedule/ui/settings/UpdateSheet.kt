package com.tideng.schedule.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tideng.schedule.BuildConfig
import com.tideng.schedule.UpdateState
import com.tideng.schedule.core.ProjectLinks
import com.tideng.schedule.data.UpdateChecker
import com.tideng.schedule.data.UpdateResult
import com.tideng.schedule.data.WindowsRelease
import com.tideng.schedule.ui.components.PillSegmentedControl
import com.tideng.schedule.ui.components.SegmentOption
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateSheet(
    state: UpdateState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
    var copied by remember { mutableStateOf(false) }
    var platform by remember { mutableStateOf(UpdatePlatform.ANDROID) }
    val windows = platform == UpdatePlatform.WINDOWS
    val prompt = if (windows) {
        ProjectLinks.WINDOWS_UPDATE_PROMPT
    } else {
        ProjectLinks.ANDROID_UPDATE_PROMPT
    }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2200)
            copied = false
        }
    }
    LaunchedEffect(platform) {
        copied = false
    }

    val colors = MaterialTheme.colorScheme
    val result = state.result
    val releaseUrl = (result as? UpdateResult.Available)?.info?.releaseUrl
        ?: UpdateChecker.RELEASES_URL
    val windowsRelease = when (val r = result) {
        is UpdateResult.Available -> r.info.windows
        is UpdateResult.UpToDate -> r.windows
        else -> null
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = colors.primary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "更新潮汐",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Android 和 Windows 都在这里，选一个顺手的方式就好。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "选择平台",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            PillSegmentedControl(
                options = listOf(
                    SegmentOption(UpdatePlatform.ANDROID, "Android"),
                    SegmentOption(UpdatePlatform.WINDOWS, "Windows")
                ),
                selected = platform,
                onSelect = { platform = it },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))
            if (windows) {
                WindowsStatusCard(windowsRelease)
            } else {
                UpdateStatusCard(
                    state = state,
                    onRetry = onRetry
                )
            }

            val available = result as? UpdateResult.Available
            if (available != null && available.info.notes.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                UpdateNotesAccordion(notes = available.info.notes)
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = if (windows) "方式一 · 下载 Windows 安装包" else "方式一 · GitHub 更新",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (windows) {
                    "Windows 版是独立安装包，下载后双击运行；首次运行可能遇到系统安全提示。"
                } else {
                    "网络顺畅的话，直接从 GitHub 下载最新安装包。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    openUrl(
                        context,
                        if (windows) {
                            windowsRelease?.downloadUrl?.ifBlank { ProjectLinks.RELEASES_URL }
                                ?: ProjectLinks.RELEASES_URL
                        } else {
                            releaseUrl
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (windows) Icons.Outlined.DesktopWindows
                    else Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (windows) {
                        windowsRelease?.let { "下载 Windows ${it.version}" }
                            ?: "前往 Releases 下载 Windows"
                    } else if (result is UpdateResult.Available) {
                        "去 GitHub 下载 ${result.info.latestVersion}"
                    } else {
                        "前往 GitHub 下载"
                    }
                )
            }
            if (windows) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = windowsRelease?.let { "文件名：${it.assetName} · 下载后双击运行" }
                        ?: "在 Releases 页面选择 Windows 安装包下载",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                TextButton(onClick = { openUrl(context, ProjectLinks.RELEASES_URL) }) {
                    Text(
                        text = "打不开 GitHub？打开 Releases 页面",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.outlineVariant.copy(alpha = 0.55f)
            )
            Spacer(Modifier.height(24.dp))

            Text(
                text = "方式二 · 让豆包帮忙",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (windows) {
                    "如果 GitHub 打不开，点右上角的复制按钮，把下面这段话发给豆包，它会按仓库地址帮你找最新的 Windows 安装包。"
                } else {
                    "如果 GitHub 打不开，别着急。点右上角的复制按钮，把下面这段话发给豆包，它会按仓库地址帮你找最新版本。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "这段话里只有仓库地址和文件名，不会带上你的学号和密码。",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary.copy(alpha = 0.88f)
            )
            Spacer(Modifier.height(12.dp))

            PromptBlock(
                prompt = prompt,
                copied = copied,
                onCopy = {
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText(
                            if (windows) "潮汐 Windows 下载提示词" else "潮汐更新提示词",
                            prompt
                        )
                    )
                    copied = true
                }
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = if (windows) {
                    "Windows 版和 Android 版使用独立版本号，账号与课表不会跨平台同步；Windows 端需要单独登录。建议只从本仓库 Releases 下载。"
                } else {
                    "覆盖安装一般不会动你的账号和课表。建议一直用同一个来源的安装包更新，会更稳妥。"
                },
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WindowsStatusCard(release: WindowsRelease?) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.primary.copy(alpha = 0.09f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DesktopWindows,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.primary
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = release?.let { "Windows 桌面版 ${it.version}" } ?: "Windows 桌面版",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "独立版本号；登录、7 列整周课表、本地缓存和设置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "桌面端",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    state: UpdateState,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val result = state.result
    val visual = when {
        state.checking -> UpdateStatusVisual(
            icon = Icons.Outlined.CloudDownload,
            title = "正在看看有没有新版本…",
            subtitle = "马上就好。",
            error = false
        )

        result is UpdateResult.Available -> UpdateStatusVisual(
            icon = Icons.Outlined.CloudDownload,
            title = "有新版本 ${result.info.latestVersion} 可以更新",
            subtitle = "可以从 GitHub 下载，也可以让豆包帮忙。",
            error = false
        )

        result is UpdateResult.UpToDate -> UpdateStatusVisual(
            icon = Icons.Outlined.CheckCircle,
            title = "已经是最新版本啦",
            subtitle = "当前版本 ${BuildConfig.VERSION_NAME}，不用再更新。",
            error = false
        )

        result is UpdateResult.Failed -> UpdateStatusVisual(
            icon = Icons.Outlined.CloudOff,
            title = "这次没能连上 GitHub",
            subtitle = "可以再试一次，或者直接用下面的方式二。",
            error = true
        )

        else -> UpdateStatusVisual(
            icon = Icons.Outlined.CloudDownload,
            title = "当前版本 ${BuildConfig.VERSION_NAME}",
            subtitle = "正在准备检查更新。",
            error = false
        )
    }

    val background = if (visual.error) {
        colors.errorContainer
    } else {
        colors.primary.copy(alpha = 0.09f)
    }
    val tint = if (visual.error) colors.error else colors.primary
    val foreground = if (visual.error) colors.onErrorContainer else colors.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (state.checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = tint
                    )
                } else {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = tint
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = visual.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = foreground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = visual.subtitle,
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
            TextButton(onClick = onRetry) {
                Text(
                    text = "再试一次",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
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
        shape = RoundedCornerShape(16.dp),
        color = colors.primary.copy(alpha = 0.06f)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Article,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(17.dp)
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
                        .size(20.dp)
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
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptBlock(
    prompt: String,
    copied: Boolean,
    onCopy: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0F1B26))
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
                    text = "更新提示词",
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

private data class UpdateStatusVisual(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val error: Boolean
)

private enum class UpdatePlatform {
    ANDROID,
    WINDOWS
}

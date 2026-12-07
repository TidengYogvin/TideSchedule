package com.tideng.schedule.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tideng.schedule.BuildConfig
import com.tideng.schedule.core.ProjectLinks
import com.tideng.schedule.core.TimetableTerms
import com.tideng.schedule.ui.components.PillSegmentedControl
import com.tideng.schedule.ui.components.SegmentOption
import java.net.URLEncoder

private enum class FeedbackCategory(val label: String) {
    BUG("Bug"),
    SUGGESTION("建议"),
    FEATURE("新功能")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeedbackSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(FeedbackCategory.BUG) }
    var showTerms by remember { mutableStateOf(false) }

    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val device = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
    val prefill = "潮汐 $version | $device"
    val formUrl = remember(prefill) {
        Uri.parse(ProjectLinks.JINSHUJU_FORM_URL)
            .buildUpon()
            .appendQueryParameter("x_field_1", prefill)
            .build()
            .toString()
    }
    val weChatFormUrl = remember(prefill) {
        Uri.parse(ProjectLinks.JINSHUJU_WECHAT_URL)
            .buildUpon()
            .appendQueryParameter("x_field_1", prefill)
            .build()
            .toString()
    }
    val subject = "[潮汐反馈][${category.label}]"
    val body = """
        反馈类型：${category.label}

        请在这里描述你遇到的问题或建议：


        ---
        潮汐版本：$version
        设备：$device
    """.trimIndent()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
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
            Text(
                text = "反馈与建议",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "遇到问题、想要新功能，都可以告诉我们。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = "反馈类型",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "金数据问卷",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "低门槛",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "不用邮箱或 GitHub，微信里选个类型、写一句话就行；版本和机型会自动带上。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    openJinshuju(context, weChatFormUrl, formUrl)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("用微信填写")
            }
            TextButton(
                onClick = {
                    onDismiss()
                    openUrl(context, formUrl)
                }
            ) {
                Text("打不开微信？用浏览器填写")
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    val issueUrl = Uri.parse(ProjectLinks.ISSUES_URL)
                        .buildUpon()
                        .appendQueryParameter("title", subject)
                        .appendQueryParameter("body", body)
                        .build()
                    onDismiss()
                    openUrl(context, issueUrl.toString())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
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

            Spacer(Modifier.height(16.dp))
            Text(
                text = "邮件反馈 · ${ProjectLinks.FEEDBACK_EMAIL}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { copyEmail(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("复制邮箱地址")
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    copyEmail(context, "邮箱地址已复制，登录后粘贴即可")
                    onDismiss()
                    openUrl(context, ProjectLinks.QQ_MAIL_URL)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("打开网页版 QQ 邮箱")
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "GitHub 需要登录；复制地址后可在任意邮箱发送，打开网页版会自动复制地址。描述时用下面的叫法，定位会更快。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(onClick = { showTerms = !showTerms }) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showTerms) "收起反馈用词" else "不知道怎么描述？看看反馈用词",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            AnimatedVisibility(
                visible = showTerms,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        for (term in TimetableTerms.TERMS) {
                            FeedbackTerm(term.term, term.description)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackTerm(term: String, description: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = term,
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun copyEmail(context: Context, message: String = "邮箱地址已复制") {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("潮汐反馈邮箱", ProjectLinks.FEEDBACK_EMAIL))
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun openJinshuju(context: Context, weChatUrl: String, browserUrl: String) {
    val weChatIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(ProjectLinks.WECHAT_WEBVIEW_PREFIX + URLEncoder.encode(weChatUrl, "UTF-8"))
    )
    val handlers = context.packageManager.queryIntentActivities(weChatIntent, 0)
    val packages = handlers.map { it.activityInfo.packageName }.distinct()

    if (packages.isEmpty()) {
        Toast.makeText(context, "没找到微信，已用浏览器打开", Toast.LENGTH_SHORT).show()
        openUrl(context, browserUrl)
        return
    }

    val launch = if (packages.size > 1) {
        Intent.createChooser(weChatIntent, "选择微信")
    } else {
        weChatIntent
    }
    runCatching { context.startActivity(launch) }
        .onFailure {
            Toast.makeText(context, "微信打开失败，已用浏览器打开", Toast.LENGTH_SHORT).show()
            openUrl(context, browserUrl)
        }
}

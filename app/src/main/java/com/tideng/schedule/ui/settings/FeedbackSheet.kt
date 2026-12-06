package com.tideng.schedule.ui.settings

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tideng.schedule.BuildConfig
import com.tideng.schedule.ui.components.PillSegmentedControl
import com.tideng.schedule.ui.components.SegmentOption

private const val ISSUES_URL = "https://github.com/tidengsijiunian/TideSchedule/issues/new"
private const val FEEDBACK_EMAIL = "tideschedule@163.com"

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

    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val device = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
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

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val issueUrl = Uri.parse(ISSUES_URL)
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
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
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
            OutlinedButton(
                onClick = {
                    val emailUri = Uri.parse("mailto:$FEEDBACK_EMAIL")
                        .buildUpon()
                        .appendQueryParameter("subject", subject)
                        .appendQueryParameter("body", body)
                        .build()
                    onDismiss()
                    sendEmail(context, emailUri)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.Email,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("发邮件到 $FEEDBACK_EMAIL", maxLines = 1)
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "GitHub 需要登录；邮件会打开你的邮箱应用。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

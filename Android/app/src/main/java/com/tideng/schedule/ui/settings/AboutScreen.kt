package com.tideng.schedule.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tideng.schedule.BuildConfig
import com.tideng.schedule.core.ProjectLinks
import com.tideng.schedule.data.UpdateChecker
import com.tideng.schedule.ui.components.BrandMark
import com.tideng.schedule.ui.components.GlassSurface

@Composable
internal fun AboutScreen(
    checking: Boolean,
    onBack: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        SettingsTopBar(title = "关于", onBack = onBack)

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark(size = 84.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "潮汐",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "TideSchedule · 湖北国土资源职业学院课表",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onBackground.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Text(
                    text = "版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "关于潮汐",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "潮汐是一个个人学习项目，用来登录学校 AIC 智能校园系统并查看课表。与湖北国土资源职业学院及 AIC 官方无关。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionTitle("平台")
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Android ${BuildConfig.VERSION_NAME} · Windows ${ProjectLinks.WINDOWS_VERSION}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Windows 桌面版已提供下载：登录、7 列整周课表、本地缓存和设置。Android 与 Windows 使用独立版本号，账号和课表不跨平台同步。iOS 暂时无法上线。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onCheckUpdate,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            enabled = !checking,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        ) {
            if (checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text("正在检查…")
            } else {
                Text("检查更新")
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = { openUrl(context, REPOSITORY_URL) },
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
            Text("在 GitHub 查看")
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("链接")
        SettingsCard {
            SettingsItem(
                icon = Icons.Outlined.Code,
                title = "GitHub 仓库",
                description = "查看源码和提交记录",
                onClick = { openUrl(context, REPOSITORY_URL) }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.Download,
                title = "发布页面",
                description = "下载 Android APK 和 Windows 安装包",
                onClick = { openUrl(context, UpdateChecker.RELEASES_URL) }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Outlined.DesktopWindows,
                title = "Windows 安装包",
                description = "Windows ${ProjectLinks.WINDOWS_VERSION} · 独立版本号",
                onClick = { openUrl(context, ProjectLinks.WINDOWS_DOWNLOAD_URL) }
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("隐私")
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "不保存密码。本机只保存学号、备注、登录会话和课表缓存；学号在界面上会打码显示。可以在账号管理里移除账号，或在设置里清除课表缓存。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "本仓库暂未添加开源许可证；如需复用代码，请先联系作者。",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onBackground.copy(alpha = 0.68f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
    }
}

private val REPOSITORY_URL = ProjectLinks.REPOSITORY_URL

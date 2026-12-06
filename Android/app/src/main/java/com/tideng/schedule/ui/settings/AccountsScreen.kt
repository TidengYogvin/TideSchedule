package com.tideng.schedule.ui.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tideng.schedule.data.SavedAccount
import com.tideng.schedule.data.maskStudentId
import com.tideng.schedule.ui.components.GlassSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AccountsScreen(
    accounts: List<SavedAccount>,
    currentAccountId: String,
    onBack: () -> Unit,
    onUpdateAlias: (String, String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onSwitchAccount: () -> Unit
) {
    var editing by remember { mutableStateOf<SavedAccount?>(null) }
    var removing by remember { mutableStateOf<SavedAccount?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        SettingsTopBar(
            title = "账号管理",
            subtitle = "只保存学号和备注，不保存密码",
            onBack = onBack
        )

        Spacer(Modifier.height(20.dp))
        Text(
            text = "登录成功后会自动记录账号，下次在登录页直接选择。每个账号的课表缓存分开保存。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        if (accounts.isEmpty()) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AccountAvatar(name = "潮", size = 56.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "还没有保存的账号",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "登录成功后会自动记录学号，密码不会保存",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            for (account in accounts) {
                AccountRow(
                    account = account,
                    current = account.studentId == currentAccountId,
                    onEditAlias = { editing = account },
                    onRemove = { removing = account }
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onSwitchAccount,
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
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("切换账号")
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "移除账号会同时删除该账号在本机的课表缓存，不影响学校服务器上的数据。",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
    }

    editing?.let { account ->
        AliasDialog(
            initialAlias = account.alias,
            title = "修改备注",
            onDismiss = { editing = null },
            onSave = { alias -> onUpdateAlias(account.studentId, alias) }
        )
    }

    removing?.let { account ->
        AlertDialog(
            onDismissRequest = { removing = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("移除这个账号？") },
            text = {
                Text(
                    "将删除「${account.displayName}」的本机记录和课表缓存，不影响学校服务器。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        removing = null
                        onRemoveAccount(account.studentId)
                    }
                ) {
                    Text(
                        text = "移除",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun AccountRow(
    account: SavedAccount,
    current: Boolean,
    onEditAlias: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountAvatar(
                name = account.alias.ifBlank { "账" },
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.alias.ifBlank { "未命名账号" },
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (current) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "当前",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = maskStudentId(account.studentId),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = remember(account.lastLoginAt) { lastLoginText(account.lastLoginAt) },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.82f)
                )
            }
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
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "移除账号",
                    tint = colors.onSurfaceVariant
                )
            }
        }
    }
}

private fun lastLoginText(timestamp: Long): String {
    if (timestamp <= 0L) return "尚未记录登录时间"
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(timestamp))
        "上次登录 $date"
    } catch (_: Exception) {
        "尚未记录登录时间"
    }
}

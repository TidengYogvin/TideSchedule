package com.tideng.schedule.desktop.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tideng.schedule.desktop.BuildInfo
import com.tideng.schedule.desktop.UiState
import com.tideng.schedule.desktop.data.SavedAccount
import com.tideng.schedule.desktop.data.maskStudentId
import com.tideng.schedule.desktop.ui.components.BrandMark
import com.tideng.schedule.desktop.ui.components.GlassSurface
import java.util.Base64

@Composable
fun LoginScreen(
    state: UiState,
    onRefreshCaptcha: () -> Unit,
    onLogin: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialStudentId = state.currentAccountId.ifBlank {
        state.savedAccounts.firstOrNull()?.studentId.orEmpty()
    }
    var username by remember(initialStudentId) { mutableStateOf(initialStudentId) }
    var password by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val captchaBitmap = remember(state.captchaDataUrl) { decodeCaptcha(state.captchaDataUrl) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 980.dp
        val cardMaxHeight = maxHeight - 64.dp
        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                LoginBrandPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 40.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoginCard(
                        state = state,
                        username = username,
                        password = password,
                        captcha = captcha,
                        showPassword = showPassword,
                        captchaBitmap = captchaBitmap,
                        onUsernameChange = { username = it },
                        onPasswordChange = { password = it },
                        onCaptchaChange = { captcha = it.filter(Char::isDigit).take(6) },
                        onTogglePassword = { showPassword = !showPassword },
                        onRefreshCaptcha = onRefreshCaptcha,
                        onLogin = { onLogin(username, password, captcha) },
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .heightIn(max = cardMaxHeight)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LoginBrandHeader()
                Spacer(Modifier.height(24.dp))
                LoginCard(
                    state = state,
                    username = username,
                    password = password,
                    captcha = captcha,
                    showPassword = showPassword,
                    captchaBitmap = captchaBitmap,
                    onUsernameChange = { username = it },
                    onPasswordChange = { password = it },
                    onCaptchaChange = { captcha = it.filter(Char::isDigit).take(6) },
                    onTogglePassword = { showPassword = !showPassword },
                    onRefreshCaptcha = onRefreshCaptcha,
                    onLogin = { onLogin(username, password, captcha) },
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        }
    }
}

@Composable
private fun LoginBrandPanel(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .padding(horizontal = 48.dp)
        ) {
            BrandMark(size = 92.dp)
            Spacer(Modifier.height(28.dp))
            Text(
                text = "潮汐 TideSchedule",
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "湖北国土资源职业学院 · 课表",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground.copy(alpha = 0.66f)
            )
            Spacer(Modifier.height(34.dp))

            FeatureLine(
                icon = { Icon(Icons.Outlined.CalendarMonth, null, tint = colors.primary) },
                title = "课表按时涨落",
                description = "整周课程、教室和老师，一眼看完。"
            )
            Spacer(Modifier.height(18.dp))
            FeatureLine(
                icon = { Icon(Icons.Outlined.CloudOff, null, tint = colors.primary) },
                title = "登录一次，整学期缓存在本机",
                description = "首次登录后静默补齐整个学期；之后看课表不需要 AIC 在线。"
            )
            Spacer(Modifier.height(18.dp))
            FeatureLine(
                icon = { Icon(Icons.Outlined.Lock, null, tint = colors.primary) },
                title = "密码不落盘",
                description = "只保存会话 cookie、学号和备注，退出登录即可断开。"
            )
        }
    }
}

@Composable
private fun FeatureLine(
    icon: @Composable () -> Unit,
    title: String,
    description: String
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(20.dp)) { icon() }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onBackground.copy(alpha = 0.62f)
            )
        }
    }
}

@Composable
private fun LoginBrandHeader() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark(size = 52.dp, glow = false)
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
                color = colors.onBackground.copy(alpha = 0.66f)
            )
        }
    }
}

@Composable
private fun LoginCard(
    state: UiState,
    username: String,
    password: String,
    captcha: String,
    showPassword: Boolean,
    captchaBitmap: ImageBitmap?,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onCaptchaChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onRefreshCaptcha: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    GlassSurface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(30.dp)
        ) {
            Text(
                text = "欢迎回来",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "登录后查看本周课表，账号和课表都会好好留在本机。",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))
            AicServerNotice()
            Spacer(Modifier.height(20.dp))

            if (state.savedAccounts.isNotEmpty()) {
                SavedAccountsSection(
                    accounts = state.savedAccounts,
                    selectedStudentId = username,
                    onSelect = onUsernameChange
                )
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.outlineVariant.copy(alpha = 0.55f)
                )
                Spacer(Modifier.height(18.dp))
            }

            FieldLabel("学号")
            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("请输入学号") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyLarge,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = tideFieldColors()
            )

            Spacer(Modifier.height(14.dp))
            FieldLabel("密码")
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("请输入密码") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyLarge,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant
                    )
                },
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            imageVector = if (showPassword) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                            tint = colors.onSurfaceVariant
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                colors = tideFieldColors()
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FieldLabel("验证码", bottomPadding = 0.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "点图片换一张",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = captcha,
                    onValueChange = onCaptchaChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("图中数字") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onLogin() }),
                    colors = tideFieldColors()
                )

                Surface(
                    onClick = onRefreshCaptcha,
                    modifier = Modifier
                        .width(148.dp)
                        .height(56.dp),
                    shape = MaterialTheme.shapes.small,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.captchaLoading -> CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary
                            )

                            captchaBitmap != null -> Image(
                                bitmap = captchaBitmap,
                                contentDescription = "验证码，点击刷新",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None
                            )

                            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.error
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "点此重试",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error
                                )
                            }
                        }
                    }
                }
            }

            if (!state.captchaLoading && state.captchaError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.captchaError,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.error
                )
            }

            AnimatedVisibility(
                visible = state.loginError != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    color = colors.errorContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = state.loginError.orEmpty(),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onErrorContainer
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                enabled = !state.loginLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.primary.copy(alpha = 0.45f),
                    disabledContentColor = colors.onPrimary.copy(alpha = 0.8f)
                )
            ) {
                if (state.loginLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = colors.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("正在登录…", style = MaterialTheme.typography.titleSmall)
                } else {
                    Text("登录", style = MaterialTheme.typography.titleSmall)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Windows ${BuildInfo.VERSION} · 只在本机保存学号、备注和课表缓存，不保存密码",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AicServerNotice() {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.primary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.20f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "登录前请确认学校 AIC 服务器已开启",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "首次登录必须连上 AIC 服务器。如果验证码加载不出来或登录失败，可能是服务器已关闭，请等学校开启后再试。登录成功、课表缓存到本机后，之后查看课表不需要 AIC 在线。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SavedAccountsSection(
    accounts: List<SavedAccount>,
    selectedStudentId: String,
    onSelect: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = "常用账号",
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 4.dp)
    ) {
        items(accounts, key = { it.studentId }) { account ->
            val selected = account.studentId == selectedStudentId
            Surface(
                onClick = { onSelect(account.studentId) },
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .heightIn(min = 54.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    colors.primaryContainer
                } else {
                    colors.surfaceVariant.copy(alpha = 0.55f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) {
                        colors.primary.copy(alpha = 0.45f)
                    } else {
                        colors.outlineVariant.copy(alpha = 0.7f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(
                                color = if (selected) {
                                    colors.primary.copy(alpha = 0.20f)
                                } else {
                                    colors.primary.copy(alpha = 0.10f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account.displayName.take(1),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = account.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = maskStudentId(account.studentId),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                colors.onPrimaryContainer.copy(alpha = 0.72f)
                            } else {
                                colors.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String, bottomPadding: androidx.compose.ui.unit.Dp = 8.dp) {
    Text(
        text = text,
        modifier = Modifier.padding(bottom = bottomPadding),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun tideFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
)

private fun decodeCaptcha(dataUrl: String?): ImageBitmap? {
    if (dataUrl.isNullOrBlank()) return null
    return runCatching {
        val comma = dataUrl.indexOf(',')
        val base64 = if (comma >= 0) dataUrl.substring(comma + 1) else dataUrl
        val bytes = Base64.getDecoder().decode(base64)
        org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

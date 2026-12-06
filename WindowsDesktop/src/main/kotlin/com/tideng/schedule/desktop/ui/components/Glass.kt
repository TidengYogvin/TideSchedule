package com.tideng.schedule.desktop.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.tideng.schedule.desktop.ui.theme.LocalGlassPhase
import com.tideng.schedule.desktop.ui.theme.LocalLiquidGlass

/**
 * 桌面端液态玻璃卡片：
 * 半透明表面 + 鼠标跟随高光 + 双层流光 + 顶缘镜面线。
 * 所有卡片共享一个动画时钟，相位只在绘制阶段读取。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    enabled: Boolean = LocalLiquidGlass.current,
    shadow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    if (!enabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = if (shadow) 2.dp else 0.dp
        ) {
            Box { content() }
        }
        return
    }

    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val phase = LocalGlassPhase.current
    var pointer by remember { mutableStateOf(Offset.Unspecified) }
    var hovered by remember { mutableStateOf(false) }
    val hover by animateFloatAsState(
        targetValue = if (hovered) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "glass-hover"
    )
    val elevation by animateDpAsState(
        targetValue = if (hovered) 22.dp else 16.dp,
        animationSpec = tween(durationMillis = 240),
        label = "glass-elevation"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit -> {
                                hovered = false
                                pointer = Offset.Unspecified
                            }
                            PointerEventType.Move -> {
                                pointer = event.changes.firstOrNull()?.position ?: pointer
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .then(
                if (shadow) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = colors.primary.copy(alpha = 0.22f + 0.08f * hover),
                        spotColor = colors.primary.copy(alpha = 0.24f + 0.10f * hover)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (dark) {
                        listOf(
                            colors.surface.copy(alpha = 0.58f),
                            colors.surface.copy(alpha = 0.28f),
                            colors.primary.copy(alpha = 0.10f)
                        )
                    } else {
                        listOf(
                            Color(0xFFF9FCFF).copy(alpha = 0.66f),
                            Color(0xFFEAF4FF).copy(alpha = 0.38f),
                            Color(0xFFDDEEFF).copy(alpha = 0.26f)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.42f else 0.94f),
                        Color.White.copy(alpha = 0.06f),
                        colors.primary.copy(alpha = if (dark) 0.36f else 0.24f)
                    )
                ),
                shape = shape
            )
    ) {
        // 左上柔光
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (dark) 0.14f else 0.50f),
                            Color.Transparent
                        ),
                        center = Offset(100f, 0f),
                        radius = 720f
                    )
                )
        )

        // 双层流光
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val p = phase.value
                    val band = size.width * 0.42f
                    val travel = size.width + band * 2f

                    val x1 = -band + travel * p
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (dark) 0.15f else 0.25f),
                                Color.Transparent
                            ),
                            start = Offset(x1, 0f),
                            end = Offset(x1 + band, size.height)
                        )
                    )

                    val x2 = -band + travel * ((p + 0.55f) % 1f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.primary.copy(alpha = if (dark) 0.12f else 0.09f),
                                Color.Transparent
                            ),
                            start = Offset(x2, 0f),
                            end = Offset(x2 + band * 0.72f, size.height)
                        )
                    )
                }
        )

        // 鼠标跟随高光
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val p = pointer
                    if (p != Offset.Unspecified) {
                        val radius = size.minDimension * 0.68f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(
                                        alpha = (if (dark) 0.12f else 0.30f) *
                                                (0.35f + 0.65f * hover)
                                    ),
                                    Color.Transparent
                                ),
                                center = p,
                                radius = radius
                            ),
                            radius = radius,
                            center = p
                        )
                        val core = radius * 0.30f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(
                                        alpha = (if (dark) 0.10f else 0.24f) * hover
                                    ),
                                    Color.Transparent
                                ),
                                center = p,
                                radius = core
                            ),
                            radius = core,
                            center = p
                        )
                    }
                }
        )

        // 顶缘镜面线
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawLine(
                        color = Color.White.copy(alpha = if (dark) 0.20f else 0.56f),
                        start = Offset(size.width * 0.06f, 1f),
                        end = Offset(size.width * 0.94f, 1f),
                        strokeWidth = 1.15f
                    )
                }
        )

        // 底部蓝色折射
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.primary.copy(alpha = if (dark) 0.11f else 0.065f)
                        )
                    )
                )
        )

        content()
    }
}

/**
 * 设置页里用的玻璃内层：外层玻璃负责透出背景，内层保持接近实色的磨砂核心，
 * 避免把浅色半透明层叠在浅色半透明层上，导致背景的方块透出来像脏阴影。
 */
@Composable
fun GlassInset(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val enabled = LocalLiquidGlass.current
    if (!enabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Box { content() }
        }
        return
    }
    val dark = colors.background.luminance() < 0.5f
    val phase = LocalGlassPhase.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (dark) {
                        listOf(
                            Color(0xFF1D3142).copy(alpha = 0.97f),
                            Color(0xFF172936).copy(alpha = 0.96f),
                            Color(0xFF12222E).copy(alpha = 0.95f)
                        )
                    } else {
                        listOf(
                            Color(0xFFFBFDFF).copy(alpha = 0.97f),
                            Color(0xFFF5FAFF).copy(alpha = 0.96f),
                            Color(0xFFEDF6FF).copy(alpha = 0.94f)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.22f else 0.62f),
                        Color.White.copy(alpha = 0.05f),
                        colors.primary.copy(alpha = 0.18f)
                    )
                ),
                shape = shape
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val p = phase.value
                    val band = size.width * 0.55f
                    val travel = size.width + band * 2f
                    val x = -band + travel * p
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (dark) 0.035f else 0.07f),
                                Color.Transparent
                            ),
                            start = Offset(x, 0f),
                            end = Offset(x + band, size.height)
                        )
                    )
                    drawLine(
                        color = Color.White.copy(alpha = if (dark) 0.16f else 0.44f),
                        start = Offset(size.width * 0.07f, 1f),
                        end = Offset(size.width * 0.93f, 1f),
                        strokeWidth = 1f
                    )
                }
        )
        content()
    }
}

/**
 * 桌面端液态玻璃背景：四团低饱和光晕 + 暗角 + 顶部柔光。
 * 关闭玻璃时只保留纯背景色。
 */
@Composable
fun LiquidBackground(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (enabled) {
            val dark = colors.background.luminance() < 0.5f
            val shiftState = rememberInfiniteTransition(label = "liquid-background").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 15000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "liquid-background-shift"
            )
            val glowA = colors.secondary.copy(alpha = if (dark) 0.30f else 0.26f)
            val glowB = colors.primary.copy(alpha = if (dark) 0.26f else 0.20f)
            val glowC = Color(0xFF6EDDD6).copy(alpha = if (dark) 0.20f else 0.15f)
            val glowD = Color(0xFF7C9CFF).copy(alpha = if (dark) 0.22f else 0.14f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(78.dp)
            ) {
                val shift = shiftState.value
                val w = size.width
                val h = size.height
                val big = size.minDimension * 0.78f
                val small = size.minDimension * 0.60f

                val c1 = Offset(w * (0.16f + 0.10f * shift), h * 0.16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowA, Color.Transparent),
                        center = c1,
                        radius = big
                    ),
                    radius = big,
                    center = c1
                )

                val c2 = Offset(w * (0.84f - 0.08f * shift), h * 0.24f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowB, Color.Transparent),
                        center = c2,
                        radius = small
                    ),
                    radius = small,
                    center = c2
                )

                val c3 = Offset(w * (0.28f + 0.06f * shift), h * 0.86f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowC, Color.Transparent),
                        center = c3,
                        radius = small
                    ),
                    radius = small,
                    center = c3
                )

                val c4 = Offset(w * (0.76f - 0.05f * shift), h * 0.78f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowD, Color.Transparent),
                        center = c4,
                        radius = big * 0.78f
                    ),
                    radius = big * 0.78f,
                    center = c4
                )

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.background.copy(alpha = 0.62f)
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.72f
                    )
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (dark) 0.035f else 0.10f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.35f
                    )
                )

                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (dark) 0.018f else 0.05f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            }
        }
        content()
    }
}

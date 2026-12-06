package com.tideng.schedule.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.dp
import com.tideng.schedule.ui.theme.LocalLiquidGlass

/**
 * 液态玻璃卡片：半透明表面 + 顶缘高光 + 蓝色边缘 + 缓慢流光。
 * 关闭时退化成普通实色 Surface，保证可读性和旧设备性能。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    enabled: Boolean = LocalLiquidGlass.current,
    content: @Composable BoxScope.() -> Unit
) {
    if (!enabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Box { content() }
        }
        return
    }

    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val transition = rememberInfiniteTransition(label = "glass-sheen")
    val sheen by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass-sheen-shift"
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = colors.primary.copy(alpha = 0.22f),
                spotColor = colors.primary.copy(alpha = 0.24f)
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
                            Color(0xFFF9FCFF).copy(alpha = 0.64f),
                            Color(0xFFEAF4FF).copy(alpha = 0.36f),
                            Color(0xFFDDEEFF).copy(alpha = 0.24f)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.36f else 0.92f),
                        Color.White.copy(alpha = 0.06f),
                        colors.primary.copy(alpha = if (dark) 0.34f else 0.22f)
                    )
                ),
                shape = shape
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (dark) 0.14f else 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(100f, 0f),
                        radius = 720f
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val band = size.width * 0.42f
                    val x = -band + (size.width + band * 2f) * sheen
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (dark) 0.14f else 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(x, 0f),
                            end = Offset(x + band, size.height)
                        )
                    )
                }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.primary.copy(alpha = if (dark) 0.10f else 0.06f)
                        )
                    )
                )
        )
        content()
    }
}

/**
 * 液态玻璃背景：低饱和蓝/青流动光晕，给玻璃层提供可折射的内容。
 * 关闭时只留主题背景色，不额外增加 GPU 负担。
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
            val transition = rememberInfiniteTransition(label = "liquid-background")
            val shift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "liquid-background-shift"
            )
            val glowA = colors.secondary.copy(alpha = if (dark) 0.30f else 0.26f)
            val glowB = colors.primary.copy(alpha = if (dark) 0.26f else 0.20f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(90.dp)
            ) {
                val w = size.width
                val h = size.height
                val big = size.minDimension * 0.75f
                val small = size.minDimension * 0.58f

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
                        colors = listOf(glowA.copy(alpha = glowA.alpha * 0.7f), Color.Transparent),
                        center = c3,
                        radius = small
                    ),
                    radius = small,
                    center = c3
                )
            }
        }
        content()
    }
}

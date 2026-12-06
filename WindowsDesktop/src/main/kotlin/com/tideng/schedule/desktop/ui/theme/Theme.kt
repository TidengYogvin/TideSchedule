package com.tideng.schedule.desktop.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private val TideLightColors = lightColorScheme(
    primary = TideBlueDeep,
    onPrimary = TideWhite,
    primaryContainer = TideBlueSoft,
    onPrimaryContainer = TideBlueDeep,
    secondary = TideBlue,
    onSecondary = TideWhite,
    secondaryContainer = TideBlueSoft,
    onSecondaryContainer = TideBlueDeep,
    background = TideBg,
    onBackground = TideText,
    surface = TideWhite,
    onSurface = TideText,
    surfaceVariant = TideBlueSoft,
    onSurfaceVariant = TideTextSub,
    surfaceTint = TideBlue,
    surfaceBright = TideWhite,
    surfaceDim = Color(0xFFDCE8F4),
    surfaceContainerLowest = TideWhite,
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = Color(0xFFF2F7FD),
    surfaceContainerHigh = Color(0xFFECF4FC),
    surfaceContainerHighest = Color(0xFFE6F0FA),
    outline = TideDivider,
    outlineVariant = TideDivider,
    error = TideError,
    onError = TideWhite,
    errorContainer = TideErrorSoft,
    onErrorContainer = TideError
)

private val TideDarkColors = darkColorScheme(
    primary = TideDarkPrimary,
    onPrimary = TideDarkOnPrimary,
    primaryContainer = TideDarkPrimaryContainer,
    onPrimaryContainer = TideDarkOnPrimaryContainer,
    secondary = TideDarkSecondary,
    onSecondary = TideDarkOnSecondary,
    secondaryContainer = TideDarkPrimaryContainer,
    onSecondaryContainer = TideDarkOnPrimaryContainer,
    background = TideDarkBg,
    onBackground = TideDarkText,
    surface = TideDarkSurface,
    onSurface = TideDarkText,
    surfaceVariant = TideDarkSurfaceVariant,
    onSurfaceVariant = TideDarkTextSub,
    surfaceTint = TideDarkPrimary,
    surfaceBright = Color(0xFF2A3B4A),
    surfaceDim = Color(0xFF0B141D),
    surfaceContainerLowest = Color(0xFF071018),
    surfaceContainerLow = Color(0xFF0F1B26),
    surfaceContainer = TideDarkSurface,
    surfaceContainerHigh = Color(0xFF1A2A38),
    surfaceContainerHighest = Color(0xFF213342),
    outline = TideDarkOutline,
    outlineVariant = TideDarkOutline.copy(alpha = 0.7f),
    error = TideDarkError,
    onError = TideDarkOnError,
    errorContainer = TideDarkErrorContainer,
    onErrorContainer = TideDarkOnErrorContainer
)

val LocalLiquidGlass = staticCompositionLocalOf { true }

/**
 * 全窗口共享的玻璃动画时钟。用 State 而不是 Float，
 * 让卡片只在绘制阶段读取相位，避免每帧重组整个界面。
 */
val LocalGlassPhase = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

@Composable
fun TideTheme(
    darkTheme: Boolean,
    liquidGlass: Boolean = true,
    content: @Composable () -> Unit
) {
    val glassPhase = rememberInfiniteTransition(label = "glass-clock").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glass-phase"
    )
    MaterialTheme(
        colorScheme = animatedColorScheme(darkTheme),
        typography = TideTypography,
        shapes = TideShapes
    ) {
        CompositionLocalProvider(
            LocalLiquidGlass provides liquidGlass,
            LocalGlassPhase provides glassPhase
        ) {
            content()
        }
    }
}

/** 深浅色切换逐帧插值，避免整棵界面硬切。 */
@Composable
private fun animatedColorScheme(darkTheme: Boolean): ColorScheme {
    val fraction by animateFloatAsState(
        targetValue = if (darkTheme) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "theme-color-fraction"
    )
    if (fraction <= 0f) return TideLightColors
    if (fraction >= 1f) return TideDarkColors

    val light = TideLightColors
    val dark = TideDarkColors
    val target = if (darkTheme) dark else light
    return target.copy(
        primary = lerp(light.primary, dark.primary, fraction),
        onPrimary = lerp(light.onPrimary, dark.onPrimary, fraction),
        primaryContainer = lerp(light.primaryContainer, dark.primaryContainer, fraction),
        onPrimaryContainer = lerp(light.onPrimaryContainer, dark.onPrimaryContainer, fraction),
        inversePrimary = lerp(light.inversePrimary, dark.inversePrimary, fraction),
        secondary = lerp(light.secondary, dark.secondary, fraction),
        onSecondary = lerp(light.onSecondary, dark.onSecondary, fraction),
        secondaryContainer = lerp(light.secondaryContainer, dark.secondaryContainer, fraction),
        onSecondaryContainer = lerp(light.onSecondaryContainer, dark.onSecondaryContainer, fraction),
        background = lerp(light.background, dark.background, fraction),
        onBackground = lerp(light.onBackground, dark.onBackground, fraction),
        surface = lerp(light.surface, dark.surface, fraction),
        onSurface = lerp(light.onSurface, dark.onSurface, fraction),
        surfaceVariant = lerp(light.surfaceVariant, dark.surfaceVariant, fraction),
        onSurfaceVariant = lerp(light.onSurfaceVariant, dark.onSurfaceVariant, fraction),
        surfaceTint = lerp(light.surfaceTint, dark.surfaceTint, fraction),
        inverseSurface = lerp(light.inverseSurface, dark.inverseSurface, fraction),
        inverseOnSurface = lerp(light.inverseOnSurface, dark.inverseOnSurface, fraction),
        error = lerp(light.error, dark.error, fraction),
        onError = lerp(light.onError, dark.onError, fraction),
        errorContainer = lerp(light.errorContainer, dark.errorContainer, fraction),
        onErrorContainer = lerp(light.onErrorContainer, dark.onErrorContainer, fraction),
        outline = lerp(light.outline, dark.outline, fraction),
        outlineVariant = lerp(light.outlineVariant, dark.outlineVariant, fraction),
        scrim = lerp(light.scrim, dark.scrim, fraction),
        surfaceBright = lerp(light.surfaceBright, dark.surfaceBright, fraction),
        surfaceDim = lerp(light.surfaceDim, dark.surfaceDim, fraction),
        surfaceContainer = lerp(light.surfaceContainer, dark.surfaceContainer, fraction),
        surfaceContainerHigh = lerp(light.surfaceContainerHigh, dark.surfaceContainerHigh, fraction),
        surfaceContainerHighest = lerp(
            light.surfaceContainerHighest,
            dark.surfaceContainerHighest,
            fraction
        ),
        surfaceContainerLow = lerp(light.surfaceContainerLow, dark.surfaceContainerLow, fraction),
        surfaceContainerLowest = lerp(
            light.surfaceContainerLowest,
            dark.surfaceContainerLowest,
            fraction
        )
    )
}

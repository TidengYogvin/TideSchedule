package com.tideng.schedule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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

/** 液态玻璃开关；组件里用它决定走玻璃还是实色 */
val LocalLiquidGlass = staticCompositionLocalOf { true }

@Composable
fun TideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    liquidGlass: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) TideDarkColors else TideLightColors,
        typography = TideTypography,
        shapes = TideShapes
    ) {
        CompositionLocalProvider(LocalLiquidGlass provides liquidGlass) {
            content()
        }
    }
}

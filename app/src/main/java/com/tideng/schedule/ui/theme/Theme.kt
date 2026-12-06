package com.tideng.schedule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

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

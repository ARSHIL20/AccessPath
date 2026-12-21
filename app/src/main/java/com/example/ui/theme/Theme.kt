package com.example.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalHighContrast = staticCompositionLocalOf { false }
val LocalAutoPlayCarousels = staticCompositionLocalOf { true }

private val DarkColorScheme = darkColorScheme(
    primary = NeonGreenPrimary,
    onPrimary = NeonGreenOnPrimary,
    primaryContainer = NeonGreenContainerDark,
    onPrimaryContainer = NeonGreenOnContainerDark,
    secondary = SecondaryGreenDark,
    onSecondary = OnSecondaryGreenDark,
    secondaryContainer = SecondaryGreenContainerDark,
    onSecondaryContainer = OnSecondaryGreenContainerDark,
    tertiary = InfoBlueDark,
    onTertiary = Color(0xFF0A1B33),
    tertiaryContainer = InfoBlueContainerDark,
    onTertiaryContainer = InfoBlueTextDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = ElevatedSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SecondaryBackgroundDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = ElevatedSurfaceDark,
    surfaceContainerHighest = Color(0xFF232D28),
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val HighContrastDarkColorScheme = DarkColorScheme.copy(
    background = Color(0xFF030504),
    surface = HighContrastSurfaceDark,
    surfaceContainer = HighContrastSurfaceDark,
    surfaceContainerLow = Color(0xFF090C0B),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = HighContrastSecondaryTextDark,
    outline = HighContrastOutlineDark,
    outlineVariant = Color(0xFF4F6459)
)

private val LightColorScheme = lightColorScheme(
    primary = LightGreenPrimary,
    onPrimary = LightGreenOnPrimary,
    primaryContainer = LightGreenContainer,
    onPrimaryContainer = LightGreenOnContainer,
    secondary = LightGreenSecondary,
    onSecondary = LightGreenOnSecondary,
    secondaryContainer = LightGreenSecondaryContainer,
    onSecondaryContainer = LightGreenOnSecondaryContainer,
    tertiary = InfoBlue,
    onTertiary = Color.White,
    tertiaryContainer = InfoBlueContainer,
    onTertiaryContainer = InfoBlueText,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = ElevatedSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = SecondaryBackgroundLight,
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = ElevatedSurfaceLight,
    surfaceContainerHighest = Color(0xFFE3ECE6),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val HighContrastLightColorScheme = LightColorScheme.copy(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF050806),
    onSurface = Color(0xFF050806),
    onSurfaceVariant = Color(0xFF28352E),
    outline = Color(0xFF2F3F36),
    outlineVariant = Color(0xFF7D9186)
)

@Composable
fun AccessPathTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    dynamicColor: Boolean = false,
    reducedMotionOverride: Boolean? = null,
    autoPlayCarousels: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReducedMotion = remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
    val reducedMotion = reducedMotionOverride ?: systemReducedMotion

    val colorScheme = when {
        dynamicColor && !highContrast && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme && highContrast -> HighContrastDarkColorScheme
        darkTheme -> DarkColorScheme
        highContrast -> HighContrastLightColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalIsDarkTheme provides darkTheme,
        LocalHighContrast provides highContrast,
        LocalAutoPlayCarousels provides (autoPlayCarousels && !reducedMotion)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

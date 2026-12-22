package com.example.ui.theme

import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized 4dp / 8dp spacing tokens (Phase 3 & 4).
 */
object AppSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val topBreathing: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 40.dp

    val minTouchTarget: Dp = 48.dp
}

object AppIconSize {
    val sm: Dp = 16.dp
    val md: Dp = 20.dp
    val lg: Dp = 24.dp
    val brandCompact: Dp = 32.dp
    val brandMedium: Dp = 48.dp
    val brandHero: Dp = 72.dp
}

object AppContentWidth {
    val authMax: Dp = 480.dp
    val readableMax: Dp = 840.dp
    val expandedMax: Dp = 1280.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object AppElevation {
    val none: Dp = 0.dp
    val subtle: Dp = 1.dp
    val card: Dp = 2.dp
    val raised: Dp = 4.dp
    val floating: Dp = 6.dp
}

object AppMotion {
    const val durationFastMs: Int = 150
    const val durationStandardMs: Int = 240
    const val durationEmphasizedMs: Int = 300

    fun <T> standardTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else durationStandardMs
    )

    fun <T> fastTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else durationFastMs
    )
}

enum class WindowLayoutTier {
    EXTRA_COMPACT, // < 360dp: 1 col, 12dp padding
    COMPACT,       // 360..599dp: 1 col, 16dp padding
    MEDIUM,        // 600..839dp: 2 cols, 24dp padding
    EXPANDED,      // 840..1199dp: 3 cols, 32dp padding
    LARGE_EXPANDED // >= 1200dp: 4 cols, 40dp padding
}

@Immutable
data class AdaptiveLayoutSpec(
    val tier: WindowLayoutTier,
    val gridColumns: Int,
    val horizontalPadding: Dp,
    val gridSpacing: Dp,
    val maxContentWidth: Dp,
    val useNavigationRail: Boolean,
    val useTwoPaneDetail: Boolean,
    val isLargeFontScale: Boolean,
    val isTablet: Boolean = false
)

/**
 * Adaptive layout computation aligned with Phase 4 responsive breakpoints and >=150% font scale adjustments.
 * Primary navigation always remains anchored at the bottom across all screen widths and orientations.
 */
fun computeAdaptiveLayoutSpec(
    availableWidthDp: Dp,
    fontScale: Float
): AdaptiveLayoutSpec {
    val width = availableWidthDp.value
    val isLargeFont = fontScale >= 1.5f
    val isTabletWidth = width >= 600f

    val (tier, baseColumns, padding) = when {
        width < 360f -> Triple(WindowLayoutTier.EXTRA_COMPACT, 1, 12.dp)
        width < 600f -> Triple(WindowLayoutTier.COMPACT, 1, 16.dp)
        width < 840f -> Triple(WindowLayoutTier.MEDIUM, 2, 24.dp)
        width < 1200f -> Triple(WindowLayoutTier.EXPANDED, 3, 32.dp)
        else -> Triple(WindowLayoutTier.LARGE_EXPANDED, 4, 40.dp)
    }

    val adjustedColumns = if (isLargeFont && baseColumns > 1) {
        (baseColumns - 1).coerceAtLeast(1)
    } else {
        baseColumns
    }

    return AdaptiveLayoutSpec(
        tier = tier,
        gridColumns = adjustedColumns,
        horizontalPadding = padding,
        gridSpacing = if (width < 360f) 12.dp else 16.dp,
        maxContentWidth = when (tier) {
            WindowLayoutTier.LARGE_EXPANDED -> AppContentWidth.expandedMax
            WindowLayoutTier.EXPANDED -> 1120.dp
            else -> availableWidthDp
        },
        useNavigationRail = false,
        useTwoPaneDetail = width >= 840f && !isLargeFont,
        isLargeFontScale = isLargeFont,
        isTablet = isTabletWidth
    )
}

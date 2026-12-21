package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AccessPathButton
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NeonGreenPrimary
import com.example.ui.theme.OnBackgroundDark
import com.example.ui.theme.OnSurfaceVariantDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimal, premium AccessPath Splash Screen rendered on exact #080B0A background.
 * Runs a subtle fade + 0.95->1.0 scale animation with optional gentle neon-green ambient glow,
 * respects reduced-motion accessibility settings, and avoids loading spinners or clutter.
 */
@Composable
fun SplashScreen(
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onMinimumDisplayComplete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Prevent Back button from leaving splash prematurely during cold launch resolution
    BackHandler(enabled = true) {}

    val reducedMotion = LocalReducedMotion.current
    val logoAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.95f) }
    val textAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val textOffsetDp = remember { Animatable(if (reducedMotion) 0f else 10f) }
    val glowAlpha = remember { Animatable(if (reducedMotion) 0.14f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            logoAlpha.snapTo(1f)
            logoScale.snapTo(1f)
            textAlpha.snapTo(1f)
            textOffsetDp.snapTo(0f)
            glowAlpha.snapTo(0.14f)
            delay(350L)
            onMinimumDisplayComplete()
        } else {
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
            }
            launch {
                glowAlpha.animateTo(
                    targetValue = 0.18f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(280L)
                launch {
                    textAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    textOffsetDp.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
                    )
                }
            }
            // Target ~1.6s opening experience without adding heavy artificial delay
            delay(1650L)
            onMinimumDisplayComplete()
        }
    }

    val splashCd = stringResource(R.string.cd_accesspath_logo)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .safeDrawingPadding()
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val smallestDimension = min(maxWidth, maxHeight)
        val logoSize = (smallestDimension * 0.28f).coerceIn(92.dp, 136.dp)
        val glowRadiusFactor = if (maxWidth > maxHeight) 0.36f else 0.48f

        // Subtle ambient neon-green glow centered behind the AccessPath mark
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = glowAlpha.value }
        ) {
            val radius = size.minDimension * glowRadiusFactor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonGreenPrimary.copy(alpha = 0.65f),
                        NeonGreenPrimary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(x = size.width / 2f, y = size.height / 2f - logoSize.toPx() * 0.22f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(x = size.width / 2f, y = size.height / 2f - logoSize.toPx() * 0.22f)
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = AppSpacing.xl)
                .widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_accesspath_logo_transparent),
                contentDescription = splashCd,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                    .testTag("splash_logo_image")
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetDp.value * density
                }
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = OnBackgroundDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_app_name")
                )

                Spacer(modifier = Modifier.height(AppSpacing.xs))

                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariantDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_tagline")
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(AppSpacing.xl))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    modifier = Modifier
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = errorMessage
                        }
                        .testTag("splash_error_container")
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariantDark,
                        textAlign = TextAlign.Center
                    )
                    AccessPathButton(
                        text = stringResource(R.string.action_retry),
                        onClick = onRetry,
                        modifier = Modifier.testTag("splash_retry_button")
                    )
                }
            }
        }
    }
}

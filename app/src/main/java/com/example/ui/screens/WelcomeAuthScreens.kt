package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccessibilityProfile
import com.example.ui.components.AccessPathButton
import com.example.ui.components.AccessPathFilterChip
import com.example.ui.components.AccessPathLogo
import com.example.ui.components.AccessPathScaffold
import com.example.ui.theme.AppContentWidth
import com.example.ui.theme.AppIconSize
import com.example.ui.theme.AppSpacing

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onSignInClick: () -> Unit,
    onContinueGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("welcome_screen")
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.xxl),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
            ) {
                AccessPathLogo(
                    showWordmark = true,
                    showTagline = true,
                    markSize = AppIconSize.brandHero
                )

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    AccessPathButton(
                        text = stringResource(R.string.action_get_started),
                        onClick = onGetStarted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_get_started_button")
                    )
                    AccessPathButton(
                        text = stringResource(R.string.action_sign_in),
                        onClick = onSignInClick,
                        isSecondary = true,
                        leadingIcon = Icons.Default.AccountCircle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_sign_in_button")
                    )
                    TextButton(
                        onClick = onContinueGuest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("welcome_guest_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_continue_guest),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private data class OnboardingPageData(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val showsProfileSelector: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    selectedProfile: AccessibilityProfile,
    onSelectProfile: (AccessibilityProfile) -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val pages = remember {
        listOf(
            OnboardingPageData(
                icon = Icons.Default.Explore,
                title = "Discover accessible places",
                description = "Check step-free entrances, washrooms, elevators, seating, and calm environments before visiting."
            ),
            OnboardingPageData(
                icon = Icons.Default.FilterAlt,
                title = "Match your needs",
                description = "AccessMatch highlights essential requirements so barriers are never hidden by averages.",
                showsProfileSelector = true
            ),
            OnboardingPageData(
                icon = Icons.Default.VolunteerActivism,
                title = "Update the community",
                description = "Share quick step checks, reviews, and temporary lift or ramp alerts."
            )
        )
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val current = pages[stepIndex]

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.readableMax),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (stepIndex > 0) stepIndex-- else onBack() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "${stepIndex + 1} / ${pages.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(stringResource(R.string.action_skip), color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.xl))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.readableMax),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = current.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )

                    Text(
                        text = current.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (current.showsProfileSelector) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            AccessibilityProfile.entries.forEach { profile ->
                                AccessPathFilterChip(
                                    selected = profile == selectedProfile,
                                    label = profile.shortName,
                                    onClick = { onSelectProfile(profile) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.xl))

            AccessPathButton(
                text = if (stepIndex < pages.lastIndex) "Next" else stringResource(R.string.action_get_started),
                onClick = { if (stepIndex < pages.lastIndex) stepIndex++ else onFinish() },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax)
                    .testTag("onboarding_next_button")
            )
        }
    }
}

/**
 * Dedicated Sign-In Screen — black & neon-green aesthetic wired directly to Firebase Auth
 * with Google Sign-In via Jetpack Credential Manager (the provisioned Firebase provider).
 */
@Composable
fun SignInScreen(
    isBusy: Boolean,
    errorMessage: String?,
    isFirebaseAvailable: Boolean = true,
    isGoogleSignInAvailable: Boolean = true,
    onGoogleSignIn: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            scrollState.animateScrollTo(0)
        }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("sign_in_screen")
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xl),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                if (onBack != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("login_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_accesspath_logo_transparent),
                        contentDescription = stringResource(R.string.cd_accesspath_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("login_logo_image")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(R.string.login_welcome_heading),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .semantics { heading() }
                            .testTag("login_welcome_heading")
                    )

                    Text(
                        text = stringResource(R.string.login_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    AuthBanner(
                        message = errorMessage,
                        isError = true,
                        onDismiss = onDismissError
                    )
                } else if (!isFirebaseAvailable || !isGoogleSignInAvailable) {
                    AuthBanner(
                        message = "Firebase Google Sign-In configuration (google-services.json) is missing in this build.",
                        isError = false,
                        onDismiss = null
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        AccessPathButton(
                            text = stringResource(R.string.action_continue_google),
                            onClick = onGoogleSignIn,
                            enabled = !isBusy && isGoogleSignInAvailable,
                            isLoading = isBusy,
                            leadingIcon = Icons.Default.AccountCircle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_with_google_button")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            modifier = Modifier.padding(top = AppSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New accounts are created automatically when you sign in with Google.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthBanner(
    message: String,
    isError: Boolean,
    onDismiss: (() -> Unit)?
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.Info,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text(
                        text = "Dismiss",
                        color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

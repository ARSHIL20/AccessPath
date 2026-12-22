package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.AuthRepository
import com.example.ui.components.AccessPathButton
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.AccessPathTextField
import com.example.ui.theme.AppContentWidth
import com.example.ui.theme.AppSpacing
import kotlinx.coroutines.delay

/**
 * Dedicated Login Screen — AccessPath black (#080B0A) & neon-green (#39FF88) design system,
 * connected to real Firebase Authentication (Email/Password + Google Sign-In).
 */
@Composable
fun SignInScreen(
    isBusy: Boolean,
    errorMessage: String?,
    isFirebaseAvailable: Boolean = true,
    isGoogleSignInAvailable: Boolean = false,
    isEmailPasswordDisabled: Boolean = false,
    firebaseProjectId: String? = null,
    firebaseConfigError: String? = null,
    onEmailPasswordSignIn: (String, String) -> Unit = { _, _ -> },
    onGoogleSignIn: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {},
    onSignUpClick: () -> Unit = {},
    onRetryEmailPassword: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    val displayError = localError ?: errorMessage
    val scrollState = rememberScrollState()

    LaunchedEffect(displayError, isEmailPasswordDisabled) {
        if (!displayError.isNullOrBlank() || isEmailPasswordDisabled) {
            scrollState.animateScrollTo(0)
        }
    }

    fun attemptSignIn() {
        if (isBusy) return
        val cleanEmail = email.trim()
        when {
            cleanEmail.isBlank() -> localError = "Please enter your email address."
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> localError = "Enter a valid email address."
            password.isBlank() -> localError = "Please enter your password."
            else -> {
                localError = null
                onEmailPasswordSignIn(cleanEmail, password)
            }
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
                .navigationBarsPadding()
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_accesspath_logo_transparent),
                        contentDescription = stringResource(R.string.cd_accesspath_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("login_logo_image")
                    )

                    Spacer(modifier = Modifier.height(2.dp))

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
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("login_subtitle")
                    )
                }

                if (isEmailPasswordDisabled) {
                    ProviderDisabledBanner(
                        projectId = firebaseProjectId,
                        message = errorMessage
                            ?: "Email/Password sign-in is disabled for Firebase project ${firebaseProjectId ?: "this project"}. Enable it in Firebase Console → Authentication → Sign-in method.",
                        showGoogleAction = isGoogleSignInAvailable,
                        onGoogleSignIn = onGoogleSignIn,
                        onRetryEmailPassword = {
                            localError = null
                            onRetryEmailPassword()
                        }
                    )
                } else if (!displayError.isNullOrBlank()) {
                    AuthBanner(
                        message = displayError,
                        isError = true,
                        onDismiss = {
                            localError = null
                            onDismissError()
                        }
                    )
                } else if (!isFirebaseAvailable) {
                    AuthBanner(
                        message = firebaseConfigError
                            ?: "Firebase Auth config (google-services.json) is missing in this build.",
                        isError = true,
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
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        AccessPathTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                localError = null
                            },
                            label = "Email address",
                            placeholder = "you@example.com",
                            leadingIcon = Icons.Default.Email,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("login_email_input")
                        )

                        AccessPathTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                localError = null
                            },
                            label = "Password",
                            placeholder = "Enter password",
                            leadingIcon = Icons.Default.Lock,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("login_toggle_password")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { attemptSignIn() }),
                            modifier = Modifier.testTag("login_password_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onForgotPasswordClick,
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("login_forgot_password_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_forgot_password),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        AccessPathButton(
                            text = stringResource(R.string.action_sign_in),
                            onClick = ::attemptSignIn,
                            enabled = !isBusy,
                            isLoading = isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_submit_button")
                        )

                        OrDivider()

                        AccessPathButton(
                            text = stringResource(R.string.action_continue_google),
                            onClick = onGoogleSignIn,
                            enabled = !isBusy && isGoogleSignInAvailable,
                            isSecondary = true,
                            leadingIcon = Icons.Default.AccountCircle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_with_google_button")
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.login_no_account),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onSignUpClick,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("login_go_to_signup_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_sign_up),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    TextButton(
                        onClick = { legalDialogTitle = "Privacy Policy" },
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("login_privacy_policy_link")
                    ) {
                        Text(
                            text = stringResource(R.string.label_privacy_policy),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { legalDialogTitle = "Terms of Service" },
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("login_terms_link")
                    ) {
                        Text(
                            text = stringResource(R.string.label_terms_of_service),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (legalDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(legalDialogTitle.orEmpty()) },
            text = {
                Text(
                    text = if (legalDialogTitle == "Privacy Policy") {
                        "AccessPath stores your profile and accessibility preferences securely in Firebase under your account UID. Passwords are never stored in plaintext, and you can export or delete your account data anytime from Profile."
                    } else {
                        "By using AccessPath, you agree to share accurate, respectful accessibility reports and barrier updates that help the community travel safely."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { legalDialogTitle = null }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

/**
 * Dedicated Sign Up Screen — real Firebase account creation with password policy & terms check.
 */
@Composable
fun SignUpScreen(
    isBusy: Boolean,
    errorMessage: String?,
    isFirebaseAvailable: Boolean = true,
    isGoogleSignInAvailable: Boolean = false,
    isEmailPasswordDisabled: Boolean = false,
    firebaseProjectId: String? = null,
    firebaseConfigError: String? = null,
    onCreateAccount: (fullName: String, email: String, password: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onLogInClick: () -> Unit,
    onBack: () -> Unit,
    onRetryEmailPassword: () -> Unit = {},
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassword by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val hasLength = password.length >= 8
    val hasUpper = password.any { it.isUpperCase() }
    val hasLower = password.any { it.isLowerCase() }
    val hasDigit = password.any { it.isDigit() }
    val displayError = localError ?: errorMessage
    val scrollState = rememberScrollState()

    LaunchedEffect(displayError, isEmailPasswordDisabled) {
        if (!displayError.isNullOrBlank() || isEmailPasswordDisabled) {
            scrollState.animateScrollTo(0)
        }
    }

    fun attemptSignUp() {
        if (isBusy) return
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        when {
            cleanName.length < 2 -> localError = "Enter your full name (at least 2 characters)."
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> localError = "Enter a valid email address."
            !AuthRepository.isStrongPassword(password) -> localError = "Password must meet all requirements below."
            password != confirmPassword -> localError = "Passwords do not match."
            !acceptedTerms -> localError = "Please accept the Terms & Privacy Policy."
            else -> {
                localError = null
                onCreateAccount(cleanName, cleanEmail, password)
            }
        }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("sign_up_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("signup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_accesspath_logo_transparent),
                        contentDescription = stringResource(R.string.cd_accesspath_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_create_account),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Save places, alerts, and accessibility preferences.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (isEmailPasswordDisabled) {
                    ProviderDisabledBanner(
                        projectId = firebaseProjectId,
                        message = errorMessage
                            ?: "Email/Password sign-up is disabled for Firebase project ${firebaseProjectId ?: "this project"}. Enable it in Firebase Console → Authentication → Sign-in method.",
                        showGoogleAction = isGoogleSignInAvailable,
                        onGoogleSignIn = onGoogleSignIn,
                        onRetryEmailPassword = {
                            localError = null
                            onRetryEmailPassword()
                        }
                    )
                } else if (!displayError.isNullOrBlank()) {
                    AuthBanner(
                        message = displayError,
                        isError = true,
                        onDismiss = {
                            localError = null
                            onDismissError()
                        }
                    )
                } else if (!isFirebaseAvailable) {
                    AuthBanner(
                        message = firebaseConfigError
                            ?: "Firebase Auth config (google-services.json) is missing in this build.",
                        isError = true,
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
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        AccessPathTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                localError = null
                            },
                            label = "Full Name",
                            placeholder = "Your name",
                            leadingIcon = Icons.Default.Person,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.testTag("signup_name_input")
                        )

                        AccessPathTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                localError = null
                            },
                            label = "Email address",
                            placeholder = "you@example.com",
                            leadingIcon = Icons.Default.Email,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_email_input")
                        )

                        AccessPathTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                localError = null
                            },
                            label = "Password",
                            leadingIcon = Icons.Default.Lock,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("signup_toggle_password")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.testTag("signup_password_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PasswordRuleRow("At least 8 characters", hasLength)
                            PasswordRuleRow("Uppercase & lowercase letters", hasUpper && hasLower)
                            PasswordRuleRow("At least one number", hasDigit)
                        }

                        AccessPathTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                localError = null
                            },
                            label = "Confirm Password",
                            leadingIcon = Icons.Default.Lock,
                            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showConfirmPassword = !showConfirmPassword },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("signup_toggle_confirm_password")
                                ) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { attemptSignUp() }),
                            modifier = Modifier.testTag("signup_confirm_password_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSpacing.minTouchTarget)
                                .clickable {
                                    acceptedTerms = !acceptedTerms
                                    localError = null
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = acceptedTerms,
                                onCheckedChange = {
                                    acceptedTerms = it
                                    localError = null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("signup_terms_checkbox")
                            )
                            Text(
                                text = "I agree to the Terms of Use & Privacy Policy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AccessPathButton(
                            text = stringResource(R.string.action_create_account),
                            onClick = ::attemptSignUp,
                            enabled = !isBusy,
                            isLoading = isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_submit_button")
                        )

                        if (isGoogleSignInAvailable) {
                            OrDivider()
                            AccessPathButton(
                                text = stringResource(R.string.action_continue_google),
                                onClick = onGoogleSignIn,
                                enabled = !isBusy,
                                isSecondary = true,
                                leadingIcon = Icons.Default.AccountCircle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_google_button")
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Already have an account?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onLogInClick,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("signup_go_to_login_button")
                    ) {
                        Text(
                            text = "Log In",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Forgot Password Screen with real Firebase reset email & resend cooldown timer.
 */
@Composable
fun ForgotPasswordScreen(
    isBusy: Boolean,
    errorMessage: String?,
    isEmailPasswordDisabled: Boolean = false,
    firebaseProjectId: String? = null,
    onSendResetEmail: (String, onSent: () -> Unit) -> Unit,
    onReturnToLogin: () -> Unit,
    onRetryEmailPassword: () -> Unit = {},
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onReturnToLogin() }

    var email by rememberSaveable { mutableStateOf("") }
    var sentSuccess by rememberSaveable { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds--
        }
    }

    val displayError = localError ?: errorMessage

    fun submitReset() {
        if (isBusy || cooldownSeconds > 0) return
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            localError = "Enter a valid email address."
            return
        }
        localError = null
        onSendResetEmail(cleanEmail) {
            sentSuccess = true
            cooldownSeconds = 60
        }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("forgot_password_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onReturnToLogin,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("forgot_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.xl))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = AppContentWidth.authMax),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_accesspath_logo_transparent),
                    contentDescription = stringResource(R.string.cd_accesspath_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Reset Password",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Enter your email to receive a password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (isEmailPasswordDisabled) {
                    ProviderDisabledBanner(
                        projectId = firebaseProjectId,
                        message = errorMessage
                            ?: "Password reset requires Email/Password sign-in to be enabled in Firebase Console.",
                        showGoogleAction = false,
                        onGoogleSignIn = {},
                        onRetryEmailPassword = {
                            localError = null
                            onRetryEmailPassword()
                        }
                    )
                } else if (!displayError.isNullOrBlank()) {
                    AuthBanner(
                        message = displayError,
                        isError = true,
                        onDismiss = {
                            localError = null
                            onDismissError()
                        }
                    )
                }

                if (sentSuccess) {
                    AuthBanner(
                        message = "Reset instructions requested for ${email.trim()}. Check your inbox and spam folder.",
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
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        AccessPathTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                localError = null
                            },
                            label = "Email address",
                            placeholder = "you@example.com",
                            leadingIcon = Icons.Default.Email,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitReset() }),
                            modifier = Modifier.testTag("forgot_email_input")
                        )

                        AccessPathButton(
                            text = when {
                                cooldownSeconds > 0 -> "Resend in ${cooldownSeconds}s"
                                sentSuccess -> "Resend Reset Link"
                                else -> stringResource(R.string.action_send_reset)
                            },
                            onClick = ::submitReset,
                            enabled = cooldownSeconds == 0 && !isBusy,
                            isLoading = isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_submit_button")
                        )

                        AccessPathButton(
                            text = "Back to Login",
                            onClick = onReturnToLogin,
                            isSecondary = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_return_login_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Text(
            text = "OR",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun PasswordRuleRow(label: String, satisfied: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProviderDisabledBanner(
    projectId: String?,
    message: String,
    showGoogleAction: Boolean,
    onGoogleSignIn: () -> Unit,
    onRetryEmailPassword: () -> Unit
) {
    val context = LocalContext.current
    val consoleUrl = if (!projectId.isNullOrBlank()) {
        "https://console.firebase.google.com/project/$projectId/authentication/providers"
    } else {
        "https://console.firebase.google.com/"
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_disabled_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showGoogleAction) {
                AccessPathButton(
                    text = stringResource(R.string.action_continue_google),
                    onClick = onGoogleSignIn,
                    leadingIcon = Icons.Default.AccountCircle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_disabled_google_button")
                )
            }

            AccessPathButton(
                text = "Open Firebase Console",
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(consoleUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                },
                isSecondary = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_firebase_console_button")
            )

            TextButton(
                onClick = onRetryEmailPassword,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSpacing.minTouchTarget)
                    .testTag("retry_email_password_button")
            ) {
                Text(
                    text = "I enabled it — try Email/Password again",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Medium
                )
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

package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.local.AccessPathDao
import com.example.data.remote.FirestoreErrorHandler
import com.example.data.remote.FirestoreSyncRepository
import com.example.model.AccessibilityProfile
import com.example.model.UserProfile
import com.example.security.SecureVault
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed class AuthSessionState {
    data object Guest : AuthSessionState()
    data class Authenticated(
        val uid: String,
        val displayName: String,
        val email: String,
        val isEmailVerified: Boolean,
        val photoUrl: String? = null
    ) : AuthSessionState()
}

sealed class StartupAuthState {
    data object Loading : StartupAuthState()
    data class Ready(val isAuthenticated: Boolean) : StartupAuthState()
    data class Error(val message: String) : StartupAuthState()
}

enum class AuthEntryDestination {
    SPLASH,
    SIGN_IN,
    SIGN_UP,
    FORGOT_PASSWORD,
    MAIN_APP
}

/**
 * Coordinates Firebase Authentication (Email/Password sign-in, registration, verification,
 * password reset, and Google Sign-In via Jetpack Credential Manager), runtime configuration
 * validation, session restoration, partial Firestore-profile recovery, Sign Out cleanup,
 * and Account Deletion. Never stores plaintext passwords or logs sensitive secrets.
 */
class AuthRepository(
    context: Context,
    private val secureVault: SecureVault = SecureVault(context),
    private val firestoreSyncRepository: FirestoreSyncRepository? = runCatching { FirestoreSyncRepository(context) }.getOrNull(),
    private val dao: AccessPathDao? = null,
    private val authGateway: AuthGateway = FirebaseAuthGateway(),
    private val configDiagnosticsProvider: (Context, String?) -> FirebaseConfigDiagnostics =
        { ctx, initErr -> FirebaseConfigValidator.inspect(ctx, initErr) },
    private val initialProfileWriter: (suspend (String, UserProfile) -> Result<Unit>)? =
        firestoreSyncRepository?.let { sync -> { uid, profile -> sync.upsertPrivateProfile(uid, profile) } },
    private val clearCredentialStateAction: suspend (Context) -> Unit = { ctx ->
        withTimeoutOrNull(2000L) {
            runCatching {
                CredentialManager.create(ctx.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
) {
    private val appContext = context.applicationContext
    private val authMutex = Mutex()
    private var sessionListenerRemover: (() -> Unit)? = null
    private var splashMinimumDone = false
    private var hasNavigatedFromSplash = false

    private val _configDiagnostics = MutableStateFlow(configDiagnosticsProvider(appContext, null))
    val configDiagnostics: StateFlow<FirebaseConfigDiagnostics> = _configDiagnostics.asStateFlow()

    val isFirebaseAuthAvailable: Boolean
        get() = authGateway.isReady

    val isGoogleSignInAvailable: Boolean
        get() = authGateway.isReady && _configDiagnostics.value.isGoogleSignInConfigured

    val firebaseProjectId: String?
        get() = _configDiagnostics.value.projectId

    val firebaseConfigError: String?
        get() = if (authGateway.isReady) null else _configDiagnostics.value.userSafeConfigErrorMessage()

    private val _startupState = MutableStateFlow<StartupAuthState>(StartupAuthState.Loading)
    val startupState: StateFlow<StartupAuthState> = _startupState.asStateFlow()

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Guest)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _entryDestination = MutableStateFlow(AuthEntryDestination.SPLASH)
    val entryDestination: StateFlow<AuthEntryDestination> = _entryDestination.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _pendingProfileSyncNotice = MutableStateFlow<String?>(null)
    val pendingProfileSyncNotice: StateFlow<String?> = _pendingProfileSyncNotice.asStateFlow()

    private val _isEmailPasswordProviderDisabled = MutableStateFlow(false)
    val isEmailPasswordProviderDisabled: StateFlow<Boolean> = _isEmailPasswordProviderDisabled.asStateFlow()

    init {
        initializeFirebaseIfConfigured()
    }

    private fun initializeFirebaseIfConfigured(): Result<Boolean> {
        val currentDiagnostics = configDiagnosticsProvider(appContext, authGateway.initializationFailureReason)
        _configDiagnostics.value = currentDiagnostics

        if (authGateway.isReady) {
            if (sessionListenerRemover == null) {
                attachSessionListener()
            }
            return Result.success(true)
        }

        val initResult = authGateway.initialize(appContext)
        val updatedDiagnostics = configDiagnosticsProvider(appContext, authGateway.initializationFailureReason)
        _configDiagnostics.value = updatedDiagnostics

        if (initResult.isSuccess && initResult.getOrDefault(false)) {
            if (sessionListenerRemover == null) {
                attachSessionListener()
            }
            _sessionState.value = authGateway.currentUser().toSessionState()
        } else if (updatedDiagnostics.missingCoreKeys.isNotEmpty()) {
            Log.w(
                TAG,
                "Firebase config incomplete: missing keys=${updatedDiagnostics.missingCoreKeys.joinToString(",")}"
            )
        }
        return initResult
    }

    private fun attachSessionListener() {
        sessionListenerRemover?.invoke()
        sessionListenerRemover = authGateway.addSessionListener { user ->
            _sessionState.value = user.toSessionState()
            if (user != null) {
                secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
                secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
                if (hasNavigatedFromSplash && _entryDestination.value != AuthEntryDestination.SPLASH) {
                    _entryDestination.value = AuthEntryDestination.MAIN_APP
                }
            } else if (hasNavigatedFromSplash && _entryDestination.value == AuthEntryDestination.MAIN_APP) {
                // Handle expired/revoked sessions by returning immediately to Login
                _entryDestination.value = AuthEntryDestination.SIGN_IN
            }
        }
    }

    fun cleanup() {
        sessionListenerRemover?.invoke()
        sessionListenerRemover = null
    }

    /**
     * Resolves Firebase initialization and active session state during cold launch.
     * Ensures Login or Home never flashes before auth resolution completes.
     */
    suspend fun resolveStartupAuth() {
        if (hasNavigatedFromSplash) return
        _startupState.value = StartupAuthState.Loading
        val initResult = initializeFirebaseIfConfigured()
        if (initResult.isFailure) {
            _startupState.value = StartupAuthState.Error(
                _configDiagnostics.value.userSafeConfigErrorMessage()
                    ?: "Unable to initialize authentication. Please check your connection and try again."
            )
            return
        }

        val resolvedUser = if (!authGateway.isReady) {
            null
        } else {
            authGateway.resolveInitialUser(timeoutMillis = 4000L)
        }

        _sessionState.value = resolvedUser.toSessionState()
        _startupState.value = StartupAuthState.Ready(isAuthenticated = resolvedUser != null)
        tryCompleteSplashNavigation()
    }

    fun markSplashMinimumDisplayComplete() {
        splashMinimumDone = true
        tryCompleteSplashNavigation()
    }

    private fun tryCompleteSplashNavigation() {
        if (hasNavigatedFromSplash) return
        val ready = _startupState.value as? StartupAuthState.Ready ?: return
        if (!splashMinimumDone) return
        hasNavigatedFromSplash = true
        _authMessage.value = null
        _entryDestination.value = if (ready.isAuthenticated) {
            AuthEntryDestination.MAIN_APP
        } else {
            AuthEntryDestination.SIGN_IN
        }
    }

    private fun AuthUserRecord?.toSessionState(): AuthSessionState {
        if (this == null) return AuthSessionState.Guest
        return AuthSessionState.Authenticated(
            uid = uid,
            displayName = displayName.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "AccessPath Member" },
            email = email,
            isEmailVerified = isEmailVerified,
            photoUrl = photoUrl
        )
    }

    fun navigateEntry(destination: AuthEntryDestination) {
        if (destination == AuthEntryDestination.MAIN_APP && authGateway.currentUser() == null) {
            _entryDestination.value = AuthEntryDestination.SIGN_IN
            return
        }
        _authMessage.value = null
        _entryDestination.value = destination
    }

    fun clearAuthMessage() {
        _authMessage.value = null
    }

    fun clearPendingProfileSyncNotice() {
        _pendingProfileSyncNotice.value = null
    }

    fun resetEmailPasswordDisabledFlag() {
        _isEmailPasswordProviderDisabled.value = false
        _authMessage.value = null
    }

    private fun missingAuthConfigMessage(): String {
        val current = configDiagnosticsProvider(appContext, authGateway.initializationFailureReason)
        _configDiagnostics.value = current
        return current.userSafeConfigErrorMessage()
            ?: "Firebase Authentication is not configured in this build."
    }

    /**
     * Real Firebase Email/Password sign-in. Never fakes success or stores passwords.
     */
    suspend fun signInWithEmailPassword(
        rawEmail: String,
        password: String
    ): Result<AuthSessionState.Authenticated> {
        if (!authMutex.tryLock()) {
            return Result.failure(IllegalStateException("Authentication already in progress."))
        }
        _isBusy.value = true
        return try {
            val email = rawEmail.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                val msg = "Please enter a valid email address."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (password.isBlank()) {
                val msg = "Please enter your password."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (!authGateway.isReady) {
                val initAttempt = initializeFirebaseIfConfigured()
                if (initAttempt.isFailure || !authGateway.isReady) {
                    val msg = missingAuthConfigMessage()
                    _authMessage.value = msg
                    return Result.failure(IllegalStateException(msg))
                }
            }

            _isEmailPasswordProviderDisabled.value = false
            _authMessage.value = null

            val user = authGateway.signInWithEmailPassword(email, password)
            val authenticated = user.toSessionState() as AuthSessionState.Authenticated
            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            _sessionState.value = authenticated
            hasNavigatedFromSplash = true
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val mapped = FirebaseAuthErrorMapper.map(AuthOperation.SIGN_IN, e, firebaseProjectId)
            Log.w(TAG, "Email sign-in failed [code=${mapped.sanitizedCode}]")
            if (mapped.marksEmailPasswordProviderDisabled) {
                _isEmailPasswordProviderDisabled.value = true
            }
            _authMessage.value = mapped.userMessage
            Result.failure(e)
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    /**
     * Real Firebase Email/Password registration:
     * 1. Validates fields cleanly without trimming password.
     * 2. Creates Firebase Auth user (`createUserWithEmailAndPassword`) & verifies non-blank UID.
     * 3. Updates Auth displayName & requests email verification (non-blocking).
     * 4. Creates private Firestore profile (`users/{uid}/private_profile/main`), separating
     *    profile storage failure from Auth creation so partial failures never falsely fail registration
     *    or leave duplicate-account loops.
     */
    suspend fun signUpWithEmailPassword(
        rawFullName: String,
        rawEmail: String,
        password: String
    ): Result<AuthSessionState.Authenticated> {
        if (!authMutex.tryLock()) {
            return Result.failure(IllegalStateException("Registration already in progress."))
        }
        _isBusy.value = true
        return try {
            val fullName = rawFullName.trim()
            val email = rawEmail.trim()
            if (fullName.length < 2) {
                val msg = "Please enter your full name (at least 2 characters)."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                val msg = "Please enter a valid email address."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (!isStrongPassword(password)) {
                val msg = "Password must be at least 8 characters and include uppercase, lowercase, and a number."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (!authGateway.isReady) {
                val initAttempt = initializeFirebaseIfConfigured()
                if (initAttempt.isFailure || !authGateway.isReady) {
                    val msg = missingAuthConfigMessage()
                    _authMessage.value = msg
                    return Result.failure(IllegalStateException(msg))
                }
            }

            _isEmailPasswordProviderDisabled.value = false
            _authMessage.value = null
            _pendingProfileSyncNotice.value = null

            // Step 1-3: Firebase Auth creation, UID assertion, displayName & verification email
            val user = authGateway.createUserWithEmailPassword(
                fullName = fullName,
                email = email,
                password = password
            )
            val resolvedEmail = user.email.ifBlank { email }

            // Step 4: Firestore profile creation separated from Auth creation
            val profileResult = persistInitialPrivateProfile(
                uid = user.uid,
                fullName = fullName,
                email = resolvedEmail,
                isVerified = user.isEmailVerified
            )
            if (profileResult != null && profileResult.isFailure) {
                val err = profileResult.exceptionOrNull()
                if (err != null) {
                    FirestoreErrorHandler.logSafeWarning("signUpUpsertPrivateProfile", err)
                }
                markPendingProfileSync(uid = user.uid, fullName = fullName, email = resolvedEmail)
                _pendingProfileSyncNotice.value =
                    "Account created! Cloud profile sync is queued and will retry automatically."
            } else {
                clearPendingProfileSync()
            }

            val authenticated = AuthSessionState.Authenticated(
                uid = user.uid,
                displayName = fullName,
                email = resolvedEmail,
                isEmailVerified = user.isEmailVerified,
                photoUrl = user.photoUrl
            )
            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            _sessionState.value = authenticated
            hasNavigatedFromSplash = true
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val mapped = FirebaseAuthErrorMapper.map(AuthOperation.SIGN_UP, e, firebaseProjectId)
            Log.w(TAG, "Email sign-up failed [code=${mapped.sanitizedCode}]")
            if (mapped.marksEmailPasswordProviderDisabled) {
                _isEmailPasswordProviderDisabled.value = true
            }
            _authMessage.value = mapped.userMessage
            Result.failure(e)
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    /**
     * Retries syncing a pending initial Firestore profile document when Auth registration
     * succeeded earlier but Firestore profile creation failed (e.g. due to offline network).
     */
    suspend fun retryPendingProfileSync(): Result<Unit> {
        val pendingUid = secureVault.getString(SecureVault.KEY_PENDING_PROFILE_SYNC_UID, "")
            .takeIf { it.isNotBlank() } ?: return Result.success(Unit)
        val currentUser = authGateway.currentUser()
        if (currentUser == null || currentUser.uid != pendingUid) {
            return Result.success(Unit)
        }
        val name = secureVault.getString(SecureVault.KEY_PENDING_PROFILE_NAME, currentUser.displayName)
            .ifBlank { currentUser.displayName }
        val email = secureVault.getString(SecureVault.KEY_PENDING_PROFILE_EMAIL, currentUser.email)
            .ifBlank { currentUser.email }

        val result = persistInitialPrivateProfile(
            uid = currentUser.uid,
            fullName = name,
            email = email,
            isVerified = currentUser.isEmailVerified
        ) ?: return Result.success(Unit)

        if (result.isSuccess) {
            clearPendingProfileSync()
            _pendingProfileSyncNotice.value = null
        }
        return result
    }

    private suspend fun persistInitialPrivateProfile(
        uid: String,
        fullName: String,
        email: String,
        isVerified: Boolean
    ): Result<Unit>? {
        val writer = initialProfileWriter ?: return null
        return try {
            writer(
                uid,
                UserProfile(
                    id = uid,
                    fullName = fullName,
                    email = email,
                    isEmailVerified = isVerified,
                    preferredProfile = AccessibilityProfile.GENERAL
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun markPendingProfileSync(uid: String, fullName: String, email: String) {
        secureVault.putString(SecureVault.KEY_PENDING_PROFILE_SYNC_UID, uid)
        secureVault.putString(SecureVault.KEY_PENDING_PROFILE_NAME, fullName)
        secureVault.putString(SecureVault.KEY_PENDING_PROFILE_EMAIL, email)
    }

    private fun clearPendingProfileSync() {
        secureVault.remove(SecureVault.KEY_PENDING_PROFILE_SYNC_UID)
        secureVault.remove(SecureVault.KEY_PENDING_PROFILE_NAME)
        secureVault.remove(SecureVault.KEY_PENDING_PROFILE_EMAIL)
    }

    /**
     * Real Firebase password reset email request.
     */
    suspend fun sendPasswordResetEmail(rawEmail: String): Result<Unit> {
        if (!authMutex.tryLock()) {
            return Result.failure(IllegalStateException("Request already in progress."))
        }
        _isBusy.value = true
        return try {
            val email = rawEmail.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                val msg = "Please enter a valid email address."
                _authMessage.value = msg
                return Result.failure(IllegalArgumentException(msg))
            }
            if (!authGateway.isReady) {
                val initAttempt = initializeFirebaseIfConfigured()
                if (initAttempt.isFailure || !authGateway.isReady) {
                    val msg = missingAuthConfigMessage()
                    _authMessage.value = msg
                    return Result.failure(IllegalStateException(msg))
                }
            }

            _isEmailPasswordProviderDisabled.value = false
            _authMessage.value = null
            authGateway.sendPasswordResetEmail(email)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val mapped = FirebaseAuthErrorMapper.map(AuthOperation.PASSWORD_RESET, e, firebaseProjectId)
            Log.w(TAG, "Password reset failed [code=${mapped.sanitizedCode}]")
            if (mapped.marksEmailPasswordProviderDisabled) {
                _isEmailPasswordProviderDisabled.value = true
            }
            _authMessage.value = mapped.userMessage
            Result.failure(e)
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    suspend fun attemptSilentGoogleSignIn(context: Context) {
        if (!authGateway.isReady || authGateway.currentUser() != null) return
        val activity = context.findActivity() ?: return
        val serverClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull()
        if (serverClientId.isNullOrBlank() || serverClientId == "placeholder_client_id") return

        try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                authGateway.signInWithGoogleIdToken(
                    idToken = googleCred.idToken,
                    fallbackName = googleCred.displayName,
                    fallbackPhoto = googleCred.profilePictureUri?.toString()
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: NoCredentialException) {
            // Silently ignore when no authorized Google account exists
        } catch (e: Exception) {
            Log.w(TAG, "Silent sign-in unavailable (${e.javaClass.simpleName})")
        }
    }

    suspend fun signInWithGoogle(context: Context): Result<AuthSessionState.Authenticated> {
        if (!authMutex.tryLock()) {
            return Result.failure(IllegalStateException("Authentication already in progress."))
        }
        _isBusy.value = true
        return try {
            val activity = context.findActivity()
                ?: return Result.failure(IllegalStateException("Activity context required for sign-in."))
            if (!authGateway.isReady) {
                val initAttempt = initializeFirebaseIfConfigured()
                if (initAttempt.isFailure || !authGateway.isReady) {
                    val msg = missingAuthConfigMessage()
                    _authMessage.value = msg
                    return Result.failure(IllegalStateException(msg))
                }
            }
            val serverClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull()
            if (serverClientId.isNullOrBlank() || serverClientId == "placeholder_client_id") {
                val msg = "Google OAuth Web Client ID is missing in Firebase configuration (default_web_client_id)."
                _authMessage.value = msg
                return Result.failure(IllegalStateException(msg))
            }

            _authMessage.value = null
            val credentialManager = CredentialManager.create(activity)
            val googleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                throw IllegalStateException("Unsupported credential type returned.")
            }
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val user = authGateway.signInWithGoogleIdToken(
                idToken = googleCred.idToken,
                fallbackName = googleCred.displayName,
                fallbackPhoto = googleCred.profilePictureUri?.toString()
            )

            val profileResult = persistInitialPrivateProfile(
                uid = user.uid,
                fullName = user.displayName,
                email = user.email,
                isVerified = user.isEmailVerified
            )
            if (profileResult != null && profileResult.isFailure) {
                markPendingProfileSync(uid = user.uid, fullName = user.displayName, email = user.email)
                _pendingProfileSyncNotice.value =
                    "Signed in! Cloud profile sync is queued and will retry automatically."
            } else {
                clearPendingProfileSync()
            }

            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            val authenticated = user.toSessionState() as AuthSessionState.Authenticated
            _sessionState.value = authenticated
            hasNavigatedFromSplash = true
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled (${e.type})")
            val msg = "Sign-in was cancelled. Please select a Google account to continue."
            _authMessage.value = msg
            Result.failure(e)
        } catch (_: NoCredentialException) {
            val msg = "No Google account available on this device. Add an account in system settings and try again."
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Google ID token parsing failed (${e.javaClass.simpleName})")
            val msg = "Could not verify the Google account token. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google credential error (${e.type})")
            val msg = "Google Sign-In failed. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            val mapped = FirebaseAuthErrorMapper.map(AuthOperation.GOOGLE_SIGN_IN, e, firebaseProjectId)
            Log.w(TAG, "Google sign-in failed [code=${mapped.sanitizedCode}]")
            _authMessage.value = mapped.userMessage
            Result.failure(e)
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    /**
     * Logs out cleanly: revokes Firebase session, clears Credential Manager state, removes
     * account-scoped local Room data and session vault keys (preserving device display prefs),
     * and redirects to Login so protected tabs aren't accessible via Back.
     */
    suspend fun signOut(context: Context) {
        if (!authMutex.tryLock()) return
        _isBusy.value = true
        try {
            withContext(NonCancellable) {
                authGateway.signOut()
                clearCredentialStateAction(context)
                dao?.clearAccountScopedData()
                secureVault.clearSessionSecrets()
            }
            _sessionState.value = AuthSessionState.Guest
            _authMessage.value = null
            _pendingProfileSyncNotice.value = null
            _entryDestination.value = AuthEntryDestination.SIGN_IN
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    suspend fun deleteAccount(context: Context): Result<Unit> {
        if (!authMutex.tryLock()) {
            return Result.failure(IllegalStateException("Operation already in progress."))
        }
        _isBusy.value = true
        return try {
            if (!authGateway.isReady) {
                return Result.failure(IllegalStateException("Account deletion requires an active signed-in session."))
            }
            val currentUser = authGateway.currentUser()
                ?: return Result.failure(IllegalStateException("No authenticated user session found."))

            _authMessage.value = null
            val uid = currentUser.uid
            withContext(NonCancellable) {
                firestoreSyncRepository?.deleteAllUserData(uid)
                dao?.clearAccountScopedData()
                secureVault.clearSessionSecrets()
                authGateway.deleteCurrentUser()
                clearCredentialStateAction(context)
            }
            _sessionState.value = AuthSessionState.Guest
            _pendingProfileSyncNotice.value = null
            _entryDestination.value = AuthEntryDestination.SIGN_IN
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val mapped = FirebaseAuthErrorMapper.map(AuthOperation.DELETE_ACCOUNT, e, firebaseProjectId)
            Log.w(TAG, "Account deletion failed [code=${mapped.sanitizedCode}]")
            _authMessage.value = mapped.userMessage
            Result.failure(e)
        } finally {
            _isBusy.value = false
            authMutex.unlock()
        }
    }

    companion object {
        private const val TAG = "AuthRepository"

        fun isStrongPassword(password: String): Boolean {
            return password.length >= 8 &&
                password.any { it.isUpperCase() } &&
                password.any { it.isLowerCase() } &&
                password.any { it.isDigit() }
        }
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    null -> null
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

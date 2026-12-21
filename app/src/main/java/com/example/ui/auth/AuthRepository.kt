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
import com.example.data.remote.FirestoreSyncRepository
import com.example.model.AccessibilityProfile
import com.example.model.UserProfile
import com.example.security.SecureVault
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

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
 * Handles real Firebase Auth (Email/Password sign-in, registration, verification, password reset,
 * and Google Sign-In via Jetpack Credential Manager), session restoration on startup, Sign Out
 * with cache/listener cleanup, and Account Deletion. Never stores plaintext passwords or fakes auth.
 */
class AuthRepository(
    context: Context,
    private val secureVault: SecureVault = SecureVault(context),
    private val firestoreSyncRepository: FirestoreSyncRepository? = runCatching { FirestoreSyncRepository(context) }.getOrNull(),
    private val dao: AccessPathDao? = null
) {
    private val appContext = context.applicationContext

    private var firebaseAuth: FirebaseAuth? = null
    private var splashMinimumDone = false
    private var hasNavigatedFromSplash = false

    val isFirebaseAuthAvailable: Boolean
        get() = firebaseAuth != null

    val isGoogleSignInAvailable: Boolean
        get() {
            if (firebaseAuth == null) return false
            val serverClientId = runCatching {
                appContext.getString(R.string.default_web_client_id)
            }.getOrNull()
            return !serverClientId.isNullOrBlank() && serverClientId != "placeholder_client_id"
        }

    val firebaseProjectId: String?
        get() = runCatching {
            appContext.getString(R.string.project_id).takeIf { it.isNotBlank() }
        }.getOrNull()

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

    private val _isEmailPasswordProviderDisabled = MutableStateFlow(false)
    val isEmailPasswordProviderDisabled: StateFlow<Boolean> = _isEmailPasswordProviderDisabled.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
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

    init {
        initializeFirebaseIfConfigured()
    }

    private fun initializeFirebaseIfConfigured(): Result<FirebaseAuth?> {
        if (firebaseAuth != null) return Result.success(firebaseAuth)
        return try {
            val app = if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            } else {
                FirebaseApp.getInstance()
            }
            if (app == null) {
                Result.success(null)
            } else {
                val instance = FirebaseAuth.getInstance(app)
                firebaseAuth = instance
                instance.addAuthStateListener(authStateListener)
                _sessionState.value = instance.currentUser.toSessionState()
                Result.success(instance)
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Firebase not configured (${e.javaClass.simpleName})")
            Result.success(null)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization error (${e.javaClass.simpleName})")
            Result.failure(e)
        }
    }

    fun cleanup() {
        firebaseAuth?.removeAuthStateListener(authStateListener)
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
                "Unable to initialize authentication. Please check your connection and try again."
            )
            return
        }

        val auth = initResult.getOrNull()
        val resolvedUser: FirebaseUser? = if (auth == null) {
            null
        } else {
            withTimeoutOrNull(4000L) {
                suspendCancellableCoroutine<FirebaseUser?> { cont ->
                    lateinit var listener: FirebaseAuth.AuthStateListener
                    listener = FirebaseAuth.AuthStateListener { firebase ->
                        firebase.removeAuthStateListener(listener)
                        if (cont.isActive) {
                            cont.resume(firebase.currentUser)
                        }
                    }
                    auth.addAuthStateListener(listener)
                    cont.invokeOnCancellation {
                        auth.removeAuthStateListener(listener)
                    }
                }
            } ?: auth.currentUser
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

    private fun FirebaseUser?.toSessionState(): AuthSessionState {
        if (this == null) return AuthSessionState.Guest
        return AuthSessionState.Authenticated(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@").orEmpty().ifBlank { "AccessPath Member" },
            email = email.orEmpty(),
            isEmailVerified = isEmailVerified,
            photoUrl = photoUrl?.toString()
        )
    }

    fun navigateEntry(destination: AuthEntryDestination) {
        if (destination == AuthEntryDestination.MAIN_APP && firebaseAuth?.currentUser == null) {
            _entryDestination.value = AuthEntryDestination.SIGN_IN
            return
        }
        _authMessage.value = null
        _entryDestination.value = destination
    }

    fun clearAuthMessage() {
        _authMessage.value = null
    }

    fun resetEmailPasswordDisabledFlag() {
        _isEmailPasswordProviderDisabled.value = false
        _authMessage.value = null
    }

    /**
     * Real Firebase Email/Password sign-in. Never fakes success or stores passwords.
     */
    suspend fun signInWithEmailPassword(
        rawEmail: String,
        password: String
    ): Result<AuthSessionState.Authenticated> {
        if (_isBusy.value) {
            return Result.failure(IllegalStateException("Authentication already in progress."))
        }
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
        val auth = firebaseAuth ?: run {
            val msg = "Firebase Authentication is not configured in this build (missing google-services.json)."
            _authMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        _isBusy.value = true
        _authMessage.value = null
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user
                ?: throw IllegalStateException("Authentication returned no user profile.")
            val authenticated = user.toSessionState() as AuthSessionState.Authenticated
            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            _sessionState.value = authenticated
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseAuthInvalidUserException) {
            val msg = when (e.errorCode) {
                "ERROR_USER_DISABLED" -> "This account has been disabled. Please contact support."
                else -> "No account found for that email address."
            }
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            val msg = "Invalid email or password. Please check your credentials."
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (e: FirebaseAuthException) {
            val msg = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> {
                    _isEmailPasswordProviderDisabled.value = true
                    "Email/Password sign-in is disabled for Firebase project ${firebaseProjectId ?: "this project"}. Enable it in Firebase Console → Authentication → Sign-in method, or tap Continue with Google."
                }
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Please contact support."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many failed attempts. Please wait a moment and try again."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Check your internet connection and retry."
                else -> "Could not sign in. Please try again."
            }
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Email sign-in failed (${e.javaClass.simpleName})")
            val msg = "Sign-in could not be completed. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    /**
     * Real Firebase Email/Password registration: creates user, updates displayName, persists
     * initial private profile document in Firestore, and requests email verification.
     */
    suspend fun signUpWithEmailPassword(
        rawFullName: String,
        rawEmail: String,
        password: String
    ): Result<AuthSessionState.Authenticated> {
        if (_isBusy.value) {
            return Result.failure(IllegalStateException("Registration already in progress."))
        }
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
        val auth = firebaseAuth ?: run {
            val msg = "Firebase Authentication is not configured in this build (missing google-services.json)."
            _authMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        _isBusy.value = true
        _authMessage.value = null
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user
                ?: throw IllegalStateException("Registration returned no user profile.")
            runCatching {
                user.updateProfile(
                    userProfileChangeRequest { displayName = fullName }
                ).await()
            }
            runCatching {
                user.sendEmailVerification().await()
            }
            runCatching {
                firestoreSyncRepository?.upsertPrivateProfile(
                    uid = user.uid,
                    profile = UserProfile(
                        id = user.uid,
                        fullName = fullName,
                        email = user.email.orEmpty(),
                        isEmailVerified = user.isEmailVerified,
                        preferredProfile = AccessibilityProfile.GENERAL
                    )
                )
            }
            val authenticated = AuthSessionState.Authenticated(
                uid = user.uid,
                displayName = fullName,
                email = user.email.orEmpty(),
                isEmailVerified = user.isEmailVerified,
                photoUrl = user.photoUrl?.toString()
            )
            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            _sessionState.value = authenticated
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: FirebaseAuthUserCollisionException) {
            val msg = "An account with this email already exists. Try logging in instead."
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (_: FirebaseAuthWeakPasswordException) {
            val msg = "Please choose a stronger password."
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (e: FirebaseAuthException) {
            val msg = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> {
                    _isEmailPasswordProviderDisabled.value = true
                    "Email/Password sign-up is disabled for Firebase project ${firebaseProjectId ?: "this project"}. Enable it in Firebase Console → Authentication → Sign-in method, or tap Continue with Google."
                }
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Check your internet connection and retry."
                else -> "Could not create account. Please try again."
            }
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Email sign-up failed (${e.javaClass.simpleName})")
            val msg = "Account creation failed. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    /**
     * Real Firebase password reset email request.
     */
    suspend fun sendPasswordResetEmail(rawEmail: String): Result<Unit> {
        if (_isBusy.value) {
            return Result.failure(IllegalStateException("Request already in progress."))
        }
        val email = rawEmail.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            val msg = "Please enter a valid email address."
            _authMessage.value = msg
            return Result.failure(IllegalArgumentException(msg))
        }
        val auth = firebaseAuth ?: run {
            val msg = "Firebase Authentication is not configured in this build (missing google-services.json)."
            _authMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        _isBusy.value = true
        _authMessage.value = null
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseAuthException) {
            val msg = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> {
                    _isEmailPasswordProviderDisabled.value = true
                    "Password reset requires Email/Password sign-in to be enabled in Firebase Console (project ${firebaseProjectId ?: "this project"} → Authentication → Sign-in method)."
                }
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Check your internet connection and retry."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many requests. Please wait before trying again."
                else -> "Could not send reset link. Please try again."
            }
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Password reset failed (${e.javaClass.simpleName})")
            val msg = "Could not send reset link. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun attemptSilentGoogleSignIn(context: Context) {
        val auth = firebaseAuth ?: return
        if (auth.currentUser != null) return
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
                auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleCred.idToken, null)
                ).await()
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
        if (_isBusy.value) {
            return Result.failure(IllegalStateException("Authentication already in progress."))
        }
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity context required for sign-in."))
        val auth = firebaseAuth
            ?: run {
                val msg = "Firebase Auth is not configured in this build (missing google-services.json)."
                _authMessage.value = msg
                return Result.failure(IllegalStateException(msg))
            }
        val serverClientId = runCatching { appContext.getString(R.string.default_web_client_id) }.getOrNull()
        if (serverClientId.isNullOrBlank() || serverClientId == "placeholder_client_id") {
            val msg = "Google OAuth Web Client ID is missing in Firebase configuration (default_web_client_id)."
            _authMessage.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        _isBusy.value = true
        _authMessage.value = null
        return try {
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
            val authResult = auth.signInWithCredential(
                GoogleAuthProvider.getCredential(googleCred.idToken, null)
            ).await()
            val user = authResult.user
                ?: throw IllegalStateException("Google authentication succeeded without a user record.")

            val resolvedName = user.displayName?.takeIf { it.isNotBlank() }
                ?: googleCred.displayName?.takeIf { it.isNotBlank() }
                ?: "AccessPath Member"
            val resolvedPhoto = user.photoUrl?.toString()
                ?: googleCred.profilePictureUri?.toString()

            runCatching {
                firestoreSyncRepository?.upsertPrivateProfile(
                    uid = user.uid,
                    profile = UserProfile(
                        id = user.uid,
                        fullName = resolvedName,
                        email = user.email.orEmpty(),
                        isEmailVerified = user.isEmailVerified,
                        preferredProfile = AccessibilityProfile.GENERAL
                    )
                )
            }

            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            val authenticated = AuthSessionState.Authenticated(
                uid = user.uid,
                displayName = resolvedName,
                email = user.email.orEmpty(),
                isEmailVerified = user.isEmailVerified,
                photoUrl = resolvedPhoto
            )
            _sessionState.value = authenticated
            _entryDestination.value = AuthEntryDestination.MAIN_APP
            Result.success(authenticated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled (${e.type}): ${e.errorMessage}")
            val msg = "Sign-in was cancelled. Please select a Google account to continue."
            _authMessage.value = msg
            Result.failure(e)
        } catch (_: NoCredentialException) {
            val msg = "No Google account available on this device. Add an account in system settings and try again."
            _authMessage.value = msg
            Result.failure(Exception(msg))
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Google ID token parsing failed: ${e.message}")
            val msg = "Could not verify the Google account token. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google credential error (${e.type}): ${e.errorMessage}")
            val msg = "Google Sign-In failed. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Firebase Google sign-in error (${e.errorCode}): ${e.message}")
            val msg = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Google Sign-In is disabled in Firebase Console for project ${firebaseProjectId ?: "this project"}. Enable it under Authentication → Sign-in method."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Check your internet connection and retry."
                else -> "Google Sign-In could not finish. Please try again."
            }
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Google sign-in failed (${e.javaClass.simpleName}): ${e.message}")
            val msg = "Could not complete Google Sign-In. Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    /**
     * Logs out cleanly: revokes Firebase session, clears Credential Manager state, removes
     * account-scoped local Room data and session vault keys (preserving device display prefs),
     * and redirects to Login so protected tabs aren't accessible via Back.
     */
    suspend fun signOut(context: Context) {
        _isBusy.value = true
        try {
            withContext(NonCancellable) {
                firebaseAuth?.signOut()
                runCatching {
                    CredentialManager.create(context.applicationContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
                dao?.clearAccountScopedData()
                secureVault.clearSessionSecrets()
            }
            _sessionState.value = AuthSessionState.Guest
            _authMessage.value = null
            _entryDestination.value = AuthEntryDestination.SIGN_IN
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun deleteAccount(context: Context): Result<Unit> {
        val auth = firebaseAuth
            ?: return Result.failure(IllegalStateException("Account deletion requires an active signed-in session."))
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("No authenticated user session found."))

        _isBusy.value = true
        _authMessage.value = null
        return try {
            val uid = currentUser.uid
            withContext(NonCancellable) {
                firestoreSyncRepository?.deleteAllUserData(uid)
                dao?.clearAccountScopedData()
                secureVault.clearSessionSecrets()
                currentUser.delete().await()
                runCatching {
                    CredentialManager.create(context.applicationContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
            }
            _sessionState.value = AuthSessionState.Guest
            _entryDestination.value = AuthEntryDestination.SIGN_IN
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            val msg = "For security, please log in again before deleting your account."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Account deletion failed (${e.javaClass.simpleName})")
            val msg = "Could not delete account. Please verify connectivity and try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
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

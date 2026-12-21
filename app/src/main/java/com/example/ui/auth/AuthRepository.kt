package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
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
import com.example.security.SecureVault
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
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
        val isEmailVerified: Boolean
    ) : AuthSessionState()
}

sealed class StartupAuthState {
    data object Loading : StartupAuthState()
    data class Ready(val isAuthenticated: Boolean) : StartupAuthState()
    data class Error(val message: String) : StartupAuthState()
}

enum class AuthEntryDestination {
    SPLASH,
    WELCOME,
    ONBOARDING,
    SIGN_IN,
    MAIN_APP
}

/**
 * Handles real Firebase Auth via Google Sign-In (Jetpack Credential Manager) exclusively,
 * session restoration on startup, Sign Out with session/cache clearing, and Account Deletion.
 * Never uses anonymous auth or disabled Email/Password auth, and never fakes authentication.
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

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _sessionState.value = user.toSessionState()
        if (user != null) {
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            // Only jump directly to MAIN_APP after the startup splash has finished resolving
            if (hasNavigatedFromSplash && _entryDestination.value != AuthEntryDestination.SPLASH) {
                _entryDestination.value = AuthEntryDestination.MAIN_APP
            }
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
            displayName = displayName?.takeIf { it.isNotBlank() } ?: "AccessPath Member",
            email = email.orEmpty(),
            isEmailVerified = isEmailVerified
        )
    }

    fun navigateEntry(destination: AuthEntryDestination) {
        _authMessage.value = null
        _entryDestination.value = destination
    }

    fun completeOnboardingAsGuest() {
        secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
        secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, true)
        _sessionState.value = AuthSessionState.Guest
        _entryDestination.value = AuthEntryDestination.MAIN_APP
        _authMessage.value = null
    }

    fun continueAsGuest() {
        secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
        secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, true)
        _sessionState.value = AuthSessionState.Guest
        _entryDestination.value = AuthEntryDestination.MAIN_APP
        _authMessage.value = null
    }

    fun clearAuthMessage() {
        _authMessage.value = null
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

            secureVault.putBoolean(SecureVault.KEY_ONBOARDING_DONE, true)
            secureVault.putBoolean(SecureVault.KEY_GUEST_MODE_ACTIVE, false)
            val authenticated = AuthSessionState.Authenticated(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "AccessPath Member",
                email = user.email.orEmpty(),
                isEmailVerified = user.isEmailVerified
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
            val msg = "Google Sign-In failed (${e.errorMessage ?: e.type}). Please try again."
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Firebase Google sign-in error (${e.errorCode}): ${e.message}")
            val msg = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Google Sign-In is disabled in Firebase Console for project ${firebaseProjectId ?: "this project"}. Enable it under Authentication → Sign-in method."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Check your internet connection and retry."
                else -> "Google Sign-In could not finish (${e.errorCode})."
            }
            _authMessage.value = msg
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Google sign-in failed (${e.javaClass.simpleName}): ${e.message}")
            val msg = "Could not complete Google Sign-In (${e.javaClass.simpleName}). Please try again."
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
            ?: return Result.failure(IllegalStateException("You are currently browsing as a guest."))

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
            val msg = "Could not delete account (${e.javaClass.simpleName}). Please verify connectivity and try again."
            _authMessage.value = msg
            Result.failure(e)
        } finally {
            _isBusy.value = false
        }
    }

    companion object {
        private const val TAG = "AuthRepository"
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    null -> null
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

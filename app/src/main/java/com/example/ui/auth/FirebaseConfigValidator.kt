package com.example.ui.auth

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

/**
 * Runtime diagnostics for injected Firebase / google-services configuration resources.
 * Never logs or exposes secret key values — only validates presence and reports key names.
 */
data class FirebaseConfigDiagnostics(
    val projectId: String?,
    val hasGoogleAppId: Boolean,
    val hasGoogleApiKey: Boolean,
    val hasWebClientId: Boolean,
    val hasFirestoreDatabaseId: Boolean,
    val missingCoreKeys: List<String>,
    val initializationFailureReason: String? = null
) {
    val isCoreAuthConfigured: Boolean
        get() = missingCoreKeys.isEmpty() && initializationFailureReason == null

    val isGoogleSignInConfigured: Boolean
        get() = isCoreAuthConfigured && hasWebClientId

    fun userSafeConfigErrorMessage(): String? {
        if (initializationFailureReason != null) {
            return initializationFailureReason
        }
        if (missingCoreKeys.isNotEmpty()) {
            return "Firebase Authentication is not configured in this build (missing ${missingCoreKeys.joinToString(", ")}). Ensure app/google-services.json matches your applicationId and rebuild."
        }
        return null
    }
}

object FirebaseConfigValidator {

    private val PLACEHOLDER_VALUES = setOf(
        "",
        "placeholder_client_id",
        "remixed-project-id",
        "YOUR_API_KEY",
        "MY_GEMINI_API_KEY",
        "MY_MAPS_API_KEY",
        "(default)"
    )

    fun inspect(
        context: Context,
        initializationFailureReason: String? = null
    ): FirebaseConfigDiagnostics {
        val projectId = readResourceString(context, "project_id")
            ?.takeIf { isValidConfigValue(it) }
        val googleAppId = readResourceString(context, "google_app_id")
            ?.takeIf { isValidConfigValue(it) }
        val googleApiKey = readResourceString(context, "google_api_key")
            ?.takeIf { isValidConfigValue(it) }
        val webClientId = readResourceString(context, "default_web_client_id")
            ?.takeIf { isValidConfigValue(it) }
        val firestoreDbId = readResourceString(context, R.string.firestore_database_id)
            ?.takeIf { isValidConfigValue(it) }

        val missingCore = buildList {
            if (projectId == null) add("project_id")
            if (googleAppId == null) add("google_app_id")
            if (googleApiKey == null) add("google_api_key")
        }

        return FirebaseConfigDiagnostics(
            projectId = projectId,
            hasGoogleAppId = googleAppId != null,
            hasGoogleApiKey = googleApiKey != null,
            hasWebClientId = webClientId != null,
            hasFirestoreDatabaseId = firestoreDbId != null,
            missingCoreKeys = missingCore,
            initializationFailureReason = initializationFailureReason
        )
    }

    private fun isValidConfigValue(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed in PLACEHOLDER_VALUES) return false
        if (trimmed.contains("placeholder", ignoreCase = true)) return false
        return true
    }

    private fun readResourceString(context: Context, resourceName: String): String? {
        val resId = context.resources.getIdentifier(resourceName, "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()
    }

    private fun readResourceString(context: Context, resId: Int): String? {
        return runCatching { context.getString(resId) }.getOrNull()
    }
}

data class MappedAuthError(
    val userMessage: String,
    val sanitizedCode: String,
    val marksEmailPasswordProviderDisabled: Boolean = false
)

enum class AuthOperation {
    SIGN_UP,
    SIGN_IN,
    GOOGLE_SIGN_IN,
    PASSWORD_RESET,
    DELETE_ACCOUNT
}

/**
 * Maps Firebase Auth SDK exceptions & error codes to accurate, user-safe messages
 * without ever echoing passwords, ID tokens, or raw internal stack traces.
 */
object FirebaseAuthErrorMapper {

    fun map(
        operation: AuthOperation,
        throwable: Throwable,
        projectId: String?
    ): MappedAuthError {
        return when (throwable) {
            is FirebaseAuthUserCollisionException -> MappedAuthError(
                userMessage = "An account with this email already exists. Try signing in instead.",
                sanitizedCode = throwable.errorCode.ifBlank { "ERROR_EMAIL_ALREADY_IN_USE" }
            )
            is FirebaseAuthWeakPasswordException -> MappedAuthError(
                userMessage = "Password is too weak. Use at least 8 characters with uppercase, lowercase, and a number.",
                sanitizedCode = throwable.errorCode.ifBlank { "ERROR_WEAK_PASSWORD" }
            )
            is FirebaseAuthInvalidUserException -> {
                val code = throwable.errorCode.ifBlank { "ERROR_USER_NOT_FOUND" }
                val message = when (code) {
                    "ERROR_USER_DISABLED" -> "This account has been disabled. Please contact support."
                    else -> "No account found for that email address."
                }
                MappedAuthError(userMessage = message, sanitizedCode = code)
            }
            is FirebaseAuthInvalidCredentialsException -> {
                val code = throwable.errorCode.ifBlank { "ERROR_INVALID_CREDENTIAL" }
                val message = when (code) {
                    "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
                    else -> when (operation) {
                        AuthOperation.SIGN_UP -> "Please enter a valid email address."
                        AuthOperation.PASSWORD_RESET -> "Please enter a valid email address."
                        else -> "Invalid email or password. Please check your credentials."
                    }
                }
                MappedAuthError(userMessage = message, sanitizedCode = code)
            }
            is FirebaseAuthRecentLoginRequiredException -> MappedAuthError(
                userMessage = "For security, please sign in again before deleting your account.",
                sanitizedCode = throwable.errorCode.ifBlank { "ERROR_CREDENTIAL_TOO_OLD_LOGIN_AGAIN" }
            )
            is FirebaseAuthException -> mapErrorCode(
                operation = operation,
                rawCode = throwable.errorCode,
                projectId = projectId
            )
            is FirebaseNetworkException -> MappedAuthError(
                userMessage = "Network error. Check your internet connection and retry.",
                sanitizedCode = "ERROR_NETWORK_REQUEST_FAILED"
            )
            is FirebaseException -> MappedAuthError(
                userMessage = fallbackMessage(operation),
                sanitizedCode = throwable.javaClass.simpleName
            )
            else -> MappedAuthError(
                userMessage = fallbackMessage(operation),
                sanitizedCode = throwable.javaClass.simpleName
            )
        }
    }

    fun mapErrorCode(
        operation: AuthOperation,
        rawCode: String,
        projectId: String?
    ): MappedAuthError {
        val code = rawCode.trim().uppercase().ifBlank { "UNKNOWN_AUTH_ERROR" }
        val projLabel = projectId ?: "this project"
        return when (code) {
            "ERROR_INVALID_EMAIL" -> MappedAuthError(
                userMessage = "Please enter a valid email address.",
                sanitizedCode = code
            )
            "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> MappedAuthError(
                userMessage = "An account with this email already exists. Try signing in instead.",
                sanitizedCode = code
            )
            "ERROR_WEAK_PASSWORD" -> MappedAuthError(
                userMessage = "Password is too weak. Use at least 8 characters with uppercase, lowercase, and a number.",
                sanitizedCode = code
            )
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" -> MappedAuthError(
                userMessage = "Invalid email or password. Please check your credentials.",
                sanitizedCode = code
            )
            "ERROR_USER_NOT_FOUND" -> MappedAuthError(
                userMessage = "No account found for that email address.",
                sanitizedCode = code
            )
            "ERROR_USER_DISABLED" -> MappedAuthError(
                userMessage = "This account has been disabled. Please contact support.",
                sanitizedCode = code
            )
            "ERROR_OPERATION_NOT_ALLOWED" -> {
                val msg = when (operation) {
                    AuthOperation.GOOGLE_SIGN_IN ->
                        "Google Sign-In is disabled in Firebase Console for project $projLabel. Enable it under Authentication → Sign-in method."
                    AuthOperation.PASSWORD_RESET ->
                        "Password reset requires Email/Password sign-in to be enabled in Firebase Console (project $projLabel → Authentication → Sign-in method)."
                    AuthOperation.SIGN_IN ->
                        "Email/Password sign-in is disabled for Firebase project $projLabel. Enable it in Firebase Console → Authentication → Sign-in method, or tap Continue with Google."
                    else ->
                        "Email/Password sign-up is disabled for Firebase project $projLabel. Enable it in Firebase Console → Authentication → Sign-in method, or tap Continue with Google."
                }
                MappedAuthError(
                    userMessage = msg,
                    sanitizedCode = code,
                    marksEmailPasswordProviderDisabled = operation != AuthOperation.GOOGLE_SIGN_IN
                )
            }
            "ERROR_CONFIGURATION_NOT_FOUND" -> MappedAuthError(
                userMessage = "Firebase Authentication is not enabled for project $projLabel yet. Enable Authentication in Firebase Console and rebuild with updated google-services.json.",
                sanitizedCode = code
            )
            "ERROR_INVALID_API_KEY" -> MappedAuthError(
                userMessage = "Firebase configuration error (invalid API key in google-services.json). Verify the Android app config in Firebase Console.",
                sanitizedCode = code
            )
            "ERROR_APP_NOT_AUTHORIZED" -> MappedAuthError(
                userMessage = "This app package or signing SHA-1 is not authorized in Firebase Console for project $projLabel.",
                sanitizedCode = code
            )
            "ERROR_NETWORK_REQUEST_FAILED" -> MappedAuthError(
                userMessage = "Network error. Check your internet connection and retry.",
                sanitizedCode = code
            )
            "ERROR_TOO_MANY_REQUESTS" -> MappedAuthError(
                userMessage = "Too many attempts. Please wait a moment and try again.",
                sanitizedCode = code
            )
            "ERROR_INTERNAL_ERROR" -> MappedAuthError(
                userMessage = "Authentication service encountered a temporary error. Please try again.",
                sanitizedCode = code
            )
            else -> MappedAuthError(
                userMessage = fallbackMessage(operation),
                sanitizedCode = code
            )
        }
    }

    private fun fallbackMessage(operation: AuthOperation): String = when (operation) {
        AuthOperation.SIGN_UP -> "Could not create account right now. Please try again."
        AuthOperation.SIGN_IN -> "Could not sign in right now. Please try again."
        AuthOperation.GOOGLE_SIGN_IN -> "Google Sign-In could not finish. Please try again."
        AuthOperation.PASSWORD_RESET -> "Could not send reset link right now. Please try again."
        AuthOperation.DELETE_ACCOUNT -> "Could not delete account. Please verify connectivity and try again."
    }
}

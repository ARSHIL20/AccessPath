package com.example.ui.auth

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class AuthUserRecord(
    val uid: String,
    val displayName: String,
    val email: String,
    val isEmailVerified: Boolean,
    val photoUrl: String? = null
)

interface AuthGateway {
    val isReady: Boolean
    val initializationFailureReason: String?

    fun initialize(appContext: Context): Result<Boolean>
    fun currentUser(): AuthUserRecord?
    fun addSessionListener(onChanged: (AuthUserRecord?) -> Unit): () -> Unit
    suspend fun resolveInitialUser(timeoutMillis: Long = 4000L): AuthUserRecord?
    suspend fun signInWithEmailPassword(email: String, password: String): AuthUserRecord
    suspend fun createUserWithEmailPassword(fullName: String, email: String, password: String): AuthUserRecord
    suspend fun sendPasswordResetEmail(email: String)
    suspend fun signInWithGoogleIdToken(
        idToken: String,
        fallbackName: String?,
        fallbackPhoto: String?
    ): AuthUserRecord
    suspend fun signOut()
    suspend fun deleteCurrentUser()
}

/**
 * Production Firebase Authentication gateway backed directly by [FirebaseApp] and [FirebaseAuth].
 */
class FirebaseAuthGateway : AuthGateway {
    private var firebaseAuth: FirebaseAuth? = null
    override var initializationFailureReason: String? = null
        private set

    override val isReady: Boolean
        get() = firebaseAuth != null

    override fun initialize(appContext: Context): Result<Boolean> {
        if (firebaseAuth != null) return Result.success(true)
        return try {
            val app = if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            } else {
                FirebaseApp.getInstance()
            }
            if (app == null) {
                initializationFailureReason = null
                Result.success(false)
            } else {
                val instance = FirebaseAuth.getInstance(app)
                firebaseAuth = instance
                initializationFailureReason = null
                Result.success(true)
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Firebase initialization skipped: missing/invalid configuration (${e.javaClass.simpleName})")
            initializationFailureReason = null
            Result.success(false)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed (${e.javaClass.simpleName})")
            initializationFailureReason = "Firebase initialization failed (${e.javaClass.simpleName})."
            Result.failure(e)
        }
    }

    override fun currentUser(): AuthUserRecord? = firebaseAuth?.currentUser?.toRecord()

    override fun addSessionListener(onChanged: (AuthUserRecord?) -> Unit): () -> Unit {
        val auth = firebaseAuth ?: return {}
        val listener = FirebaseAuth.AuthStateListener { firebase ->
            onChanged(firebase.currentUser?.toRecord())
        }
        auth.addAuthStateListener(listener)
        return { auth.removeAuthStateListener(listener) }
    }

    override suspend fun resolveInitialUser(timeoutMillis: Long): AuthUserRecord? {
        val auth = firebaseAuth ?: return null
        val user = withTimeoutOrNull(timeoutMillis) {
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
        return user?.toRecord()
    }

    override suspend fun signInWithEmailPassword(email: String, password: String): AuthUserRecord {
        val auth = requireAuth()
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Authentication returned no user profile.")
        if (user.uid.isBlank()) throw IllegalStateException("Authentication returned an empty UID.")
        return user.toRecord()
    }

    override suspend fun createUserWithEmailPassword(
        fullName: String,
        email: String,
        password: String
    ): AuthUserRecord {
        val auth = requireAuth()
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Registration returned no user profile.")
        if (user.uid.isBlank()) throw IllegalStateException("Registration returned an empty UID.")

        try {
            user.updateProfile(
                userProfileChangeRequest { displayName = fullName }
            ).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Display name update failed after registration (${e.javaClass.simpleName})")
        }

        try {
            user.sendEmailVerification().await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Verification email dispatch skipped (${e.javaClass.simpleName})")
        }

        return user.toRecord(fallbackDisplayName = fullName, fallbackEmail = email)
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        val auth = requireAuth()
        auth.sendPasswordResetEmail(email).await()
    }

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        fallbackName: String?,
        fallbackPhoto: String?
    ): AuthUserRecord {
        val auth = requireAuth()
        val result = auth.signInWithCredential(
            GoogleAuthProvider.getCredential(idToken, null)
        ).await()
        val user = result.user ?: throw IllegalStateException("Google authentication succeeded without a user record.")
        if (user.uid.isBlank()) throw IllegalStateException("Google authentication returned an empty UID.")
        return user.toRecord(fallbackDisplayName = fallbackName, fallbackPhoto = fallbackPhoto)
    }

    override suspend fun signOut() {
        firebaseAuth?.signOut()
    }

    override suspend fun deleteCurrentUser() {
        val user = firebaseAuth?.currentUser
            ?: throw IllegalStateException("No authenticated user session found.")
        user.delete().await()
    }

    private fun requireAuth(): FirebaseAuth =
        firebaseAuth ?: throw IllegalStateException("Firebase Authentication is not initialized.")

    private fun FirebaseUser.toRecord(
        fallbackDisplayName: String? = null,
        fallbackEmail: String? = null,
        fallbackPhoto: String? = null
    ): AuthUserRecord {
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: fallbackDisplayName?.takeIf { it.isNotBlank() }
            ?: resolvedEmail.substringBefore("@").ifBlank { "AccessPath Member" }
        return AuthUserRecord(
            uid = uid,
            displayName = resolvedName,
            email = resolvedEmail,
            isEmailVerified = isEmailVerified,
            photoUrl = photoUrl?.toString() ?: fallbackPhoto
        )
    }

    companion object {
        private const val TAG = "FirebaseAuthGateway"
    }
}

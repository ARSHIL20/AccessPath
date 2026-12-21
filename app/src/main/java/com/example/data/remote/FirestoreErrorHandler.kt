package com.example.data.remote

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Classifies Firestore errors without exposing raw internal stack traces,
 * database IDs, or PII to end users.
 */
object FirestoreErrorHandler {
    private const val TAG = "FirestoreSync"

    fun userFriendlyMessage(throwable: Throwable): String {
        if (throwable is FirebaseFirestoreException) {
            return when (throwable.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You do not have permission to sync this change. Sign in with Google and try again."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Please sign in with Google to sync your personal data."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Cloud sync is temporarily unavailable offline. Changes stay saved locally."
                FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                    "One or more fields exceeded allowed cloud limits."
                else -> "Could not sync with cloud storage right now."
            }
        }
        return "Could not sync with cloud storage right now."
    }

    fun logSafeWarning(operation: String, throwable: Throwable) {
        val codeName = (throwable as? FirebaseFirestoreException)?.code?.name ?: throwable.javaClass.simpleName
        Log.w(TAG, "Operation '$operation' failed ($codeName)")
    }
}

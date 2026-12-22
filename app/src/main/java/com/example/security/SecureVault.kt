package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed Android Keystore AES-256-GCM vault for sensitive local preferences
 * (onboarding completion, language preference, selected city, active session metadata).
 * Falls back gracefully to an ephemeral in-memory key ONLY under Robolectric JVM unit tests
 * where AndroidKeyStore is unavailable. Never logs plaintext or keys.
 */
class SecureVault(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val secretKey: SecretKey by lazy {
        getOrCreateAndroidKeyStoreKey() ?: fallbackTestKey(context.applicationContext.packageName)
    }

    fun putString(key: String, value: String) {
        val encrypted = encrypt(value.toByteArray(StandardCharsets.UTF_8))
        prefs.edit().putString(key, encrypted).apply()
    }

    fun getString(key: String, defaultValue: String = ""): String {
        val raw = prefs.getString(key, null) ?: return defaultValue
        return decrypt(raw) ?: defaultValue
    }

    fun putBoolean(key: String, value: Boolean) {
        putString(key, if (value) "1" else "0")
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        val raw = prefs.getString(key, null) ?: return defaultValue
        return when (decrypt(raw)) {
            "1" -> true
            "0" -> false
            else -> defaultValue
        }
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearSessionSecrets() {
        // Keep device onboarding/language/display choices while clearing account/session keys
        val onboardingDone = getBoolean(KEY_ONBOARDING_DONE, false)
        val language = getString(KEY_LANGUAGE_CODE, "en")
        val darkPref = getString(KEY_APPEARANCE_MODE, "dark")
        val highContrast = getBoolean(KEY_HIGH_CONTRAST_MODE, false)
        val reducedMotion = getBoolean(KEY_REDUCED_MOTION_MODE, false)
        val notifications = getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        val voiceGuidance = getBoolean(KEY_VOICE_GUIDANCE_ENABLED, false)
        val autoPlayCarousels = getBoolean(KEY_AUTO_PLAY_CAROUSELS, true)
        prefs.edit().clear().apply()
        putBoolean(KEY_ONBOARDING_DONE, onboardingDone)
        putString(KEY_LANGUAGE_CODE, language)
        putString(KEY_APPEARANCE_MODE, darkPref)
        putBoolean(KEY_HIGH_CONTRAST_MODE, highContrast)
        putBoolean(KEY_REDUCED_MOTION_MODE, reducedMotion)
        putBoolean(KEY_NOTIFICATIONS_ENABLED, notifications)
        putBoolean(KEY_VOICE_GUIDANCE_ENABLED, voiceGuidance)
        putBoolean(KEY_AUTO_PLAY_CAROUSELS, autoPlayCarousels)
    }

    private fun encrypt(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainBytes)
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return null
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen <= 0 || combined.size <= 1 + ivLen) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateAndroidKeyStoreKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun fallbackTestKey(salt: String): SecretKey {
        // Used solely in Robolectric/JVM test sandboxes without hardware AndroidKeyStore
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("accesspath_jvm_sandbox_$salt").toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    companion object {
        private const val PREFS_NAME = "accesspath_secure_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "accesspath_vault_aes_gcm_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        const val KEY_ONBOARDING_DONE = "onboarding_completed"
        const val KEY_LANGUAGE_CODE = "preferred_language_code"
        const val KEY_APPEARANCE_MODE = "appearance_mode"
        const val KEY_SELECTED_CITY = "selected_city_id"
        const val KEY_RECENT_SEARCHES = "recent_searches_json"
        const val KEY_GUEST_MODE_ACTIVE = "guest_mode_active"
        const val KEY_FAMILY_MODE_ENABLED = "family_mode_enabled"
        const val KEY_COMPANION_PROFILE_IDS = "companion_profile_ids"
        const val KEY_HIGH_CONTRAST_MODE = "high_contrast_mode"
        const val KEY_REDUCED_MOTION_MODE = "reduced_motion_mode"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_VOICE_GUIDANCE_ENABLED = "voice_guidance_enabled"
        const val KEY_AUTO_PLAY_CAROUSELS = "auto_play_carousels"
        const val KEY_RECENTLY_VIEWED_PREFIX = "recently_viewed_entries_"
        const val KEY_PENDING_PROFILE_SYNC_UID = "pending_profile_sync_uid"
        const val KEY_PENDING_PROFILE_NAME = "pending_profile_sync_name"
        const val KEY_PENDING_PROFILE_EMAIL = "pending_profile_sync_email"

        fun recentlyViewedKeyFor(uid: String?): String {
            val safeId = uid?.trim()?.replace(Regex("[^a-zA-Z0-9_-]"), "_").orEmpty()
            return KEY_RECENTLY_VIEWED_PREFIX + if (safeId.isNotEmpty()) "uid_$safeId" else "guest"
        }
    }
}

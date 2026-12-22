package com.example.data

import com.example.data.local.AccessPathDao
import com.example.data.local.RoomMappers.toDomain
import com.example.data.local.RoomMappers.toEntity
import com.example.data.remote.FirestoreSyncRepository
import com.example.model.AccessibilityPassport
import com.example.model.AccessibilityProfile
import com.example.model.DefaultPassports
import com.example.model.PassportProfile
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.UserProfile
import com.example.security.SecureVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class UserProfileRepository(
    private val dao: AccessPathDao? = null,
    private val secureVault: SecureVault? = null,
    private val firestoreSync: FirestoreSyncRepository? = null
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val defaultGuestProfile = UserProfile(
        id = "guest_local",
        fullName = "Guest Visitor",
        email = "",
        phone = "",
        location = "San Francisco, CA",
        avatarIndex = 0,
        preferredProfile = AccessibilityProfile.WHEELCHAIR,
        bio = "Browsing locally. Sign in with Google anytime to back up accessibility preferences and saved plans.",
        isEmailVerified = false,
        reviewsCount = 0,
        helpfulVotesCount = 0,
        savedPlacesCount = 0
    )

    private val _userProfile = MutableStateFlow(defaultGuestProfile)
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _accessibilityPassport = MutableStateFlow(loadInitialPassport())
    val accessibilityPassport: StateFlow<AccessibilityPassport> = _accessibilityPassport.asStateFlow()

    private val _isProfileSyncPending = MutableStateFlow(false)
    val isProfileSyncPending: StateFlow<Boolean> = _isProfileSyncPending.asStateFlow()

    @Volatile
    private var activeUid: String? = null
    private var cloudSyncJob: Job? = null

    init {
        if (dao != null) {
            repoScope.launch {
                dao.observeUserProfile().collect { entity ->
                    if (entity != null) {
                        _userProfile.value = entity.toDomain()
                    }
                }
            }
            repoScope.launch {
                dao.observeAccessibilityPassport().collect { entity ->
                    if (entity != null) {
                        val domain = entity.toDomain()
                        val familyEnabled = secureVault?.getBoolean(SecureVault.KEY_FAMILY_MODE_ENABLED, false) ?: false
                        val companionIds = secureVault?.getString(SecureVault.KEY_COMPANION_PROFILE_IDS, "")
                            ?.split(",")
                            ?.map { it.trim() }
                            ?.filter { it.isNotBlank() }
                            ?.toSet()
                            ?: emptySet()
                        _accessibilityPassport.value = domain.copy(
                            familyModeEnabled = familyEnabled,
                            companionProfileIds = companionIds
                        )
                    }
                }
            }
        }
    }

    private fun loadInitialPassport(): AccessibilityPassport {
        val base = DefaultPassports.initialPassport
        val familyEnabled = secureVault?.getBoolean(SecureVault.KEY_FAMILY_MODE_ENABLED, false) ?: false
        val companionIds = secureVault?.getString(SecureVault.KEY_COMPANION_PROFILE_IDS, "")
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        return base.copy(familyModeEnabled = familyEnabled, companionProfileIds = companionIds)
    }

    fun bindAuthenticatedUser(
        uid: String?,
        displayName: String?,
        email: String?,
        isVerified: Boolean
    ) {
        if (uid == null) {
            activeUid = null
            cloudSyncJob?.cancel()
            _isProfileSyncPending.value = false
            _userProfile.value = defaultGuestProfile
            return
        }

        activeUid = uid
        val current = _userProfile.value
        val seeded = current.copy(
            id = uid,
            fullName = if (current.id != uid || current.id == "guest_local" || current.fullName == "Guest Visitor") {
                displayName?.takeIf { it.isNotBlank() } ?: "AccessPath Member"
            } else current.fullName,
            email = email?.takeIf { it.isNotBlank() } ?: current.email,
            isEmailVerified = isVerified
        )
        _userProfile.value = seeded
        persistProfile(seeded)

        val sync = firestoreSync ?: return
        cloudSyncJob?.cancel()
        cloudSyncJob = repoScope.launch {
            launch {
                sync.observePrivateProfile(uid).collect { dto ->
                    if (dto != null) {
                        val pref = AccessibilityProfile.entries.find { it.id == dto.preferredProfileId }
                            ?: _userProfile.value.preferredProfile
                        val merged = _userProfile.value.copy(
                            id = uid,
                            fullName = dto.fullName.ifBlank { _userProfile.value.fullName },
                            email = dto.email.ifBlank { _userProfile.value.email },
                            phone = dto.phone,
                            location = dto.location.ifBlank { _userProfile.value.location },
                            bio = dto.bio,
                            avatarIndex = dto.avatarIndex,
                            preferredProfile = pref,
                            isEmailVerified = isVerified
                        )
                        _userProfile.value = merged
                        dao?.upsertUserProfile(merged.toEntity())
                        _isProfileSyncPending.value = false
                    } else {
                        val upsertResult = sync.upsertPrivateProfile(uid, _userProfile.value)
                        _isProfileSyncPending.value = upsertResult.isFailure
                        if (upsertResult.isSuccess) {
                            secureVault?.remove(SecureVault.KEY_PENDING_PROFILE_SYNC_UID)
                            secureVault?.remove(SecureVault.KEY_PENDING_PROFILE_NAME)
                            secureVault?.remove(SecureVault.KEY_PENDING_PROFILE_EMAIL)
                        }
                    }
                }
            }
            launch {
                sync.observeAccessibilityPreferences(uid).collect { dto ->
                    if (dto != null) {
                        val currentPassport = _accessibilityPassport.value
                        val targetId = dto.activeProfileId.takeIf { id ->
                            currentPassport.profiles.any { it.id == id }
                        } ?: currentPassport.activeProfileId
                        val ess = dto.essentialRequirements.mapNotNull { RequirementKey.fromId(it) }.toSet()
                        val pref = dto.preferredRequirements.mapNotNull { RequirementKey.fromId(it) }.toSet()
                        val updatedProfiles = currentPassport.profiles.map { profile ->
                            if (profile.id == targetId && ess.isNotEmpty()) {
                                profile.copy(
                                    essentialRequirements = ess,
                                    preferredRequirements = pref - ess
                                )
                            } else profile
                        }
                        val nextPassport = currentPassport.copy(
                            activeProfileId = targetId,
                            profiles = updatedProfiles,
                            familyModeEnabled = dto.familyModeEnabled,
                            privacy = PrivacyPreferences(
                                minimizeLocationCollection = dto.minimizeLocationCollection,
                                shareProfileInReviews = dto.shareProfileInReviews,
                                hidePersonalChecklistNotes = dto.hidePersonalChecklistNotes
                            )
                        )
                        _accessibilityPassport.value = nextPassport
                        secureVault?.putBoolean(SecureVault.KEY_FAMILY_MODE_ENABLED, dto.familyModeEnabled)
                        dao?.upsertAccessibilityPassport(nextPassport.toEntity())
                    } else {
                        val lang = secureVault?.getString(SecureVault.KEY_LANGUAGE_CODE, "en") ?: "en"
                        sync.upsertAccessibilityPreferences(
                            uid = uid,
                            passport = _accessibilityPassport.value,
                            familyModeEnabled = _accessibilityPassport.value.familyModeEnabled,
                            preferredLanguage = lang
                        )
                    }
                }
            }
        }
    }

    fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        avatarIndex: Int,
        preferredProfile: AccessibilityProfile,
        bio: String
    ): UserProfile {
        val updated = _userProfile.value.copy(
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            location = location.trim(),
            avatarIndex = avatarIndex,
            preferredProfile = preferredProfile,
            bio = bio.trim()
        )
        _userProfile.value = updated
        persistProfile(updated)

        val matchingPassport = _accessibilityPassport.value.profiles.find { it.baseProfile == preferredProfile }
        if (matchingPassport != null && matchingPassport.id != _accessibilityPassport.value.activeProfileId) {
            selectPassportProfile(matchingPassport.id)
        }
        return updated
    }

    fun selectPassportProfile(profileId: String) {
        val current = _accessibilityPassport.value
        val target = current.profiles.find { it.id == profileId } ?: return
        val updated = current.copy(activeProfileId = target.id)
        _accessibilityPassport.value = updated
        persistPassport(updated)

        val updatedUser = _userProfile.value.copy(preferredProfile = target.baseProfile)
        _userProfile.value = updatedUser
        persistProfile(updatedUser)
    }

    fun selectBaseAccessibilityProfile(profile: AccessibilityProfile) {
        val current = _accessibilityPassport.value
        val matching = current.profiles.find { it.baseProfile == profile }
        if (matching != null) {
            val updated = current.copy(activeProfileId = matching.id)
            _accessibilityPassport.value = updated
            persistPassport(updated)
        }
        val updatedUser = _userProfile.value.copy(preferredProfile = profile)
        _userProfile.value = updatedUser
        persistProfile(updatedUser)
    }

    fun setFamilyMode(enabled: Boolean, companionIds: Set<String>) {
        val cleanCompanions = companionIds.filterNot { it == _accessibilityPassport.value.activeProfileId }.toSet()
        val updated = _accessibilityPassport.value.copy(
            familyModeEnabled = enabled,
            companionProfileIds = cleanCompanions
        )
        _accessibilityPassport.value = updated
        secureVault?.putBoolean(SecureVault.KEY_FAMILY_MODE_ENABLED, enabled)
        secureVault?.putString(SecureVault.KEY_COMPANION_PROFILE_IDS, cleanCompanions.joinToString(","))
        persistPassport(updated)
    }

    fun createPassportProfile(
        name: String,
        baseProfile: AccessibilityProfile,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ): PassportProfile {
        val cleanName = name.trim().ifBlank { "Custom Profile" }
        val newProfile = PassportProfile(
            id = "passport_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            baseProfile = baseProfile,
            essentialRequirements = essentialRequirements,
            preferredRequirements = preferredRequirements - essentialRequirements
        )
        val current = _accessibilityPassport.value
        val updated = current.copy(
            activeProfileId = newProfile.id,
            profiles = current.profiles + newProfile
        )
        _accessibilityPassport.value = updated
        persistPassport(updated)
        return newProfile
    }

    fun updatePassportRequirements(
        profileId: String,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) {
        val current = _accessibilityPassport.value
        val updatedProfiles = current.profiles.map { profile ->
            if (profile.id == profileId) {
                profile.copy(
                    essentialRequirements = essentialRequirements,
                    preferredRequirements = preferredRequirements - essentialRequirements
                )
            } else {
                profile
            }
        }
        val updated = current.copy(profiles = updatedProfiles)
        _accessibilityPassport.value = updated
        persistPassport(updated)
    }

    fun updatePrivacyPreferences(privacy: PrivacyPreferences) {
        val updated = _accessibilityPassport.value.copy(privacy = privacy)
        _accessibilityPassport.value = updated
        persistPassport(updated)
    }

    fun incrementReviewCount() {
        val updated = _userProfile.value.copy(reviewsCount = _userProfile.value.reviewsCount + 1)
        _userProfile.value = updated
        persistProfile(updated)
    }

    fun updateSavedPlacesCount(count: Int) {
        val current = _userProfile.value
        if (current.savedPlacesCount != count) {
            val updated = current.copy(savedPlacesCount = count)
            _userProfile.value = updated
            persistProfile(updated)
        }
    }

    private fun persistProfile(profile: UserProfile) {
        dao?.let { d ->
            repoScope.launch {
                d.upsertUserProfile(profile.toEntity())
            }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.upsertPrivateProfile(uid, profile)
            }
        }
    }

    private fun persistPassport(passport: AccessibilityPassport) {
        dao?.let { d ->
            repoScope.launch {
                d.upsertAccessibilityPassport(passport.toEntity())
            }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            val lang = secureVault?.getString(SecureVault.KEY_LANGUAGE_CODE, "en") ?: "en"
            repoScope.launch {
                firestoreSync.upsertAccessibilityPreferences(
                    uid = uid,
                    passport = passport,
                    familyModeEnabled = passport.familyModeEnabled,
                    preferredLanguage = lang
                )
            }
        }
    }
}

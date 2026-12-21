package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityPassport
import com.example.model.AccessibilityProfile
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageInfo
import com.example.model.JourneyStageType
import com.example.model.Place
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.Review
import com.example.model.SavedVisitPlan
import com.example.model.SensoryProfileDetails
import com.example.model.UserProfile
import com.example.model.VisitChecklistItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfileDto(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val bio: String = "",
    val avatarIndex: Int = 0,
    val preferredProfileId: String = AccessibilityProfile.WHEELCHAIR.id,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAccessibilityPreferencesDto(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val activeProfileId: String = "passport_wheelchair",
    val essentialRequirements: List<String> = emptyList(),
    val preferredRequirements: List<String> = emptyList(),
    val familyModeEnabled: Boolean = false,
    val minimizeLocationCollection: Boolean = true,
    val shareProfileInReviews: Boolean = false,
    val hidePersonalChecklistNotes: Boolean = true,
    val preferredLanguage: String = "en",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreBookmarkDto(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val placeId: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreVisitPlanDto(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val placeId: String = "",
    val plannedDateLabel: String = "",
    val notes: String = "",
    val checklistItems: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCommunityVenueDto(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val name: String = "",
    val category: String = "",
    val address: String = "",
    val neighborhood: String = "",
    val description: String = "",
    val openingHours: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val supportedTags: List<String> = emptyList(),
    val amenityDetails: List<String> = emptyList(),
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val contactPhone: String = "",
    val website: String = "",
    val coverPhotoId: String = "",
    val photoCount: Int = 0,
    val accessibilityFeatures: Map<String, String> = emptyMap(),
    val potentialBarriersNote: String = "",
    val verificationStatus: String = "unverified",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCommunityReviewDto(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val placeId: String = "",
    val authorDisplayName: String = "",
    val authorRole: String = "",
    val stepFreeRating: Int = 5,
    val liftsRating: Int = 5,
    val washroomsRating: Int = 5,
    val seatingRating: Int = 5,
    val wayfindingRating: Int = 5,
    val comment: String = "",
    val helpfulCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreBarrierReportDto(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val placeId: String = "",
    val stageId: String = "",
    val title: String = "",
    val description: String = "",
    val severityName: String = "MODERATE",
    val statusName: String = "ACTIVE",
    val confirmationsCount: Int = 1,
    val disputesCount: Int = 0,
    val expiresAtMillis: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Cloud Firestore zero-trust sync repository bound exclusively to the provisioned
 * named database (`R.string.firestore_database_id`).
 * Never logs PII and rejects unauthenticated writes cleanly.
 */
class FirestoreSyncRepository(context: Context) {

    private val appContext = context.applicationContext
    private val firestore: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        require(dbId.isNotBlank() && dbId != "(default)") {
            "Provisioned firestore_database_id is missing."
        }
        FirebaseFirestore.getInstance(dbId)
    }

    fun observePrivateProfile(uid: String): Flow<FirestoreUserProfileDto?> {
        return firestore.collection("users").document(uid)
            .collection("private_profile").document("main")
            .snapshots()
            .map { snap -> snap.toObject(FirestoreUserProfileDto::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observePrivateProfile", e)
                emit(null)
            }
    }

    fun observeAccessibilityPreferences(uid: String): Flow<FirestoreAccessibilityPreferencesDto?> {
        return firestore.collection("users").document(uid)
            .collection("accessibility_preferences").document("main")
            .snapshots()
            .map { snap -> snap.toObject(FirestoreAccessibilityPreferencesDto::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeAccessibilityPreferences", e)
                emit(null)
            }
    }

    fun observeBookmarks(uid: String): Flow<Set<String>> {
        return firestore.collection("users").document(uid)
            .collection("bookmarks")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(FirestoreBookmarkDto::class.java)?.placeId }.toSet()
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeBookmarks", e)
                emit(emptySet())
            }
    }

    fun observeVisitPlans(uid: String): Flow<List<SavedVisitPlan>> {
        return firestore.collection("users").document(uid)
            .collection("visit_plans")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val dto = doc.toObject(FirestoreVisitPlanDto::class.java) ?: return@mapNotNull null
                    SavedVisitPlan(
                        placeId = dto.placeId,
                        plannedDateLabel = dto.plannedDateLabel,
                        notes = dto.notes,
                        checklist = dto.checklistItems.mapIndexed { idx, label ->
                            VisitChecklistItem(id = "chk_$idx", label = label, isChecked = false)
                        },
                        updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeVisitPlans", e)
                emit(emptyList())
            }
    }

    fun observeCommunityVenues(): Flow<List<Place>> {
        return firestore.collection("community_venues")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val dto = doc.toObject(FirestoreCommunityVenueDto::class.java) ?: return@mapNotNull null
                    dto.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeCommunityVenues", e)
                emit(emptyList())
            }
    }

    fun observeCommunityReviews(): Flow<List<Review>> {
        return firestore.collection("community_reviews")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val dto = doc.toObject(FirestoreCommunityReviewDto::class.java) ?: return@mapNotNull null
                    dto.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeCommunityReviews", e)
                emit(emptyList())
            }
    }

    fun observeBarrierReports(): Flow<List<BarrierReport>> {
        return firestore.collection("barrier_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val dto = doc.toObject(FirestoreBarrierReportDto::class.java) ?: return@mapNotNull null
                    dto.toDomain()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.logSafeWarning("observeBarrierReports", e)
                emit(emptyList())
            }
    }

    suspend fun upsertPrivateProfile(uid: String, profile: UserProfile): Result<Unit> = safeMutation("upsertPrivateProfile") {
        val ref = firestore.collection("users").document(uid)
            .collection("private_profile").document("main")
        val existing = ref.get().await()
        if (existing.exists()) {
            ref.update(
                mapOf(
                    "fullName" to profile.fullName.take(100).ifBlank { "AccessPath User" },
                    "email" to profile.email.take(200),
                    "phone" to profile.phone.take(40),
                    "location" to profile.location.take(120),
                    "bio" to profile.bio.take(500),
                    "avatarIndex" to profile.avatarIndex.coerceIn(0, 10),
                    "preferredProfileId" to profile.preferredProfile.id.take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to profile.fullName.take(100).ifBlank { "AccessPath User" },
                    "email" to profile.email.take(200),
                    "phone" to profile.phone.take(40),
                    "location" to profile.location.take(120),
                    "bio" to profile.bio.take(500),
                    "avatarIndex" to profile.avatarIndex.coerceIn(0, 10),
                    "preferredProfileId" to profile.preferredProfile.id.take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertAccessibilityPreferences(
        uid: String,
        passport: AccessibilityPassport,
        familyModeEnabled: Boolean,
        preferredLanguage: String
    ): Result<Unit> = safeMutation("upsertAccessibilityPreferences") {
        val active = passport.activeProfile
        val lang = if (preferredLanguage == "hi") "hi" else "en"
        val ref = firestore.collection("users").document(uid)
            .collection("accessibility_preferences").document("main")
        val existing = ref.get().await()
        if (existing.exists()) {
            ref.update(
                mapOf(
                    "activeProfileId" to passport.activeProfileId.take(64),
                    "essentialRequirements" to active.essentialRequirements.take(20).map { it.id },
                    "preferredRequirements" to active.preferredRequirements.take(20).map { it.id },
                    "familyModeEnabled" to familyModeEnabled,
                    "minimizeLocationCollection" to passport.privacy.minimizeLocationCollection,
                    "shareProfileInReviews" to passport.privacy.shareProfileInReviews,
                    "hidePersonalChecklistNotes" to passport.privacy.hidePersonalChecklistNotes,
                    "preferredLanguage" to lang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "activeProfileId" to passport.activeProfileId.take(64),
                    "essentialRequirements" to active.essentialRequirements.take(20).map { it.id },
                    "preferredRequirements" to active.preferredRequirements.take(20).map { it.id },
                    "familyModeEnabled" to familyModeEnabled,
                    "minimizeLocationCollection" to passport.privacy.minimizeLocationCollection,
                    "shareProfileInReviews" to passport.privacy.shareProfileInReviews,
                    "hidePersonalChecklistNotes" to passport.privacy.hidePersonalChecklistNotes,
                    "preferredLanguage" to lang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun setBookmark(uid: String, placeId: String, bookmarked: Boolean): Result<Unit> =
        safeMutation("setBookmark") {
            val safeId = sanitizeDocId(placeId)
            val ref = firestore.collection("users").document(uid)
                .collection("bookmarks").document(safeId)
            if (bookmarked) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "placeId" to safeId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
        }

    suspend fun upsertVisitPlan(uid: String, plan: SavedVisitPlan): Result<Unit> =
        safeMutation("upsertVisitPlan") {
            val safeId = sanitizeDocId(plan.placeId)
            val ref = firestore.collection("users").document(uid)
                .collection("visit_plans").document(safeId)
            val existing = ref.get().await()
            val items = plan.checklist.take(30).map { it.label.take(120) }
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "plannedDateLabel" to plan.plannedDateLabel.take(100).ifBlank { "Upcoming Visit" },
                        "notes" to plan.notes.take(1000),
                        "checklistItems" to items,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "placeId" to safeId,
                        "plannedDateLabel" to plan.plannedDateLabel.take(100).ifBlank { "Upcoming Visit" },
                        "notes" to plan.notes.take(1000),
                        "checklistItems" to items,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteVisitPlan(uid: String, placeId: String): Result<Unit> =
        safeMutation("deleteVisitPlan") {
            firestore.collection("users").document(uid)
                .collection("visit_plans").document(sanitizeDocId(placeId))
                .delete()
                .await()
        }

    suspend fun publishCommunityVenue(uid: String, place: Place): Result<Unit> =
        safeMutation("publishCommunityVenue") {
            val safeId = sanitizeDocId(place.id)
            firestore.collection("community_venues").document(safeId)
                .set(
                    mapOf(
                        "authorUid" to uid,
                        "name" to place.name.take(140),
                        "category" to place.category.take(60),
                        "address" to place.address.take(200),
                        "neighborhood" to place.neighborhood.take(100),
                        "description" to place.description.take(1000),
                        "openingHours" to place.openingHours.take(120),
                        "lat" to place.lat.coerceIn(-90.0, 90.0),
                        "lng" to place.lng.coerceIn(-180.0, 180.0),
                        "supportedTags" to place.supportedTags.take(10).map { it.id },
                        "amenityDetails" to place.amenityDetails.take(25).map { it.take(160) },
                        "city" to place.city.take(80),
                        "state" to place.state.take(80),
                        "pinCode" to place.pinCode.take(16),
                        "contactPhone" to place.contactPhone.take(40),
                        "website" to place.website.take(240),
                        "coverPhotoId" to place.coverPhotoId.take(128),
                        "photoCount" to place.photoCount.coerceIn(0, 500),
                        "accessibilityFeatures" to place.accessibilityFeatures.entries.take(25).associate { it.key to it.value.name },
                        "potentialBarriersNote" to place.potentialBarriersNote.take(500),
                        "verificationStatus" to if (place.verificationStatus in setOf("unverified", "community_reported", "verified")) place.verificationStatus else "community_reported",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun publishReview(uid: String, review: Review): Result<Unit> =
        safeMutation("publishReview") {
            val safeId = sanitizeDocId(review.id)
            firestore.collection("community_reviews").document(safeId)
                .set(
                    mapOf(
                        "authorUid" to uid,
                        "placeId" to sanitizeDocId(review.placeId),
                        "authorDisplayName" to review.authorName.take(80).ifBlank { "Community Visitor" },
                        "authorRole" to review.authorRole.take(60).ifBlank { "Community Visitor" },
                        "stepFreeRating" to review.stepFreeRating.coerceIn(1, 5),
                        "liftsRating" to review.liftsRating.coerceIn(1, 5),
                        "washroomsRating" to review.washroomsRating.coerceIn(1, 5),
                        "seatingRating" to review.seatingRating.coerceIn(1, 5),
                        "wayfindingRating" to review.wayfindingRating.coerceIn(1, 5),
                        "comment" to review.comment.take(1000).let { if (it.length < 3) "$it   " else it },
                        "helpfulCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun publishBarrierReport(uid: String, report: BarrierReport): Result<Unit> =
        safeMutation("publishBarrierReport") {
            val safeId = sanitizeDocId(report.id)
            val safeSeverity = when (report.severity) {
                BarrierSeverity.CRITICAL -> "CRITICAL"
                BarrierSeverity.MODERATE -> "MODERATE"
                BarrierSeverity.LOW -> "LOW"
            }
            firestore.collection("barrier_reports").document(safeId)
                .set(
                    mapOf(
                        "authorUid" to uid,
                        "placeId" to sanitizeDocId(report.placeId),
                        "stageId" to report.stage.id.take(64),
                        "title" to report.title.take(140),
                        "description" to report.description.take(600),
                        "severityName" to safeSeverity,
                        "statusName" to "ACTIVE",
                        "confirmationsCount" to 1,
                        "disputesCount" to 0,
                        "expiresAtMillis" to report.expiresAtMillis.coerceAtLeast(System.currentTimeMillis() + 3600_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun resolveBarrierReport(barrierId: String): Result<Unit> =
        safeMutation("resolveBarrierReport") {
            firestore.collection("barrier_reports").document(sanitizeDocId(barrierId))
                .update(
                    mapOf(
                        "statusName" to "RESOLVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun deleteAllUserData(uid: String): Result<Unit> = safeMutation("deleteAllUserData") {
        val userDoc = firestore.collection("users").document(uid)
        listOf("private_profile", "accessibility_preferences", "bookmarks", "visit_plans").forEach { sub ->
            val docs = userDoc.collection(sub).get().await()
            docs.documents.forEach { it.reference.delete().await() }
        }
    }

    private suspend fun <T> safeMutation(operation: String, block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            FirestoreErrorHandler.logSafeWarning(operation, e)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "doc_" + System.currentTimeMillis() }
    }

    private fun FirestoreCommunityVenueDto.toDomain(): Place {
        val parsedTags = supportedTags.mapNotNull { AccessibilityCategory.fromId(it) }.toSet()
        return Place(
            id = id,
            name = name,
            category = category,
            address = address,
            neighborhood = neighborhood,
            description = description,
            supportedTags = parsedTags,
            amenityDetails = amenityDetails,
            openingHours = openingHours.ifBlank { "Hours not specified" },
            lat = lat,
            lng = lng,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Community submitted",
                lightingCondition = "Standard",
                crowdingLevel = "Moderate",
                quietSpaceAvailable = null,
                sensoryNotes = "Submitted by community contributor."
            ),
            journeyStages = listOf(
                JourneyStageInfo(
                    stage = JourneyStageType.ENTRANCE,
                    availability = if (parsedTags.contains(AccessibilityCategory.STEP_FREE)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN,
                    evidence = if (parsedTags.contains(AccessibilityCategory.STEP_FREE)) "Step-free entry recorded by contributor" else "Pending confirmation",
                    lastUpdatedLabel = formatTimestamp(updatedAt),
                    isSampleData = false
                )
            ),
            supportedRequirements = buildMap {
                put(
                    RequirementKey.STEP_FREE_ENTRY,
                    when {
                        accessibilityFeatures["wheelchair_accessible_entrance"] == "AVAILABLE" ||
                            accessibilityFeatures["step_free_entrance"] == "AVAILABLE" -> FeatureAvailability.AVAILABLE
                        accessibilityFeatures["wheelchair_accessible_entrance"] == "UNAVAILABLE" ||
                            accessibilityFeatures["step_free_entrance"] == "UNAVAILABLE" -> FeatureAvailability.UNAVAILABLE
                        parsedTags.contains(AccessibilityCategory.STEP_FREE) -> FeatureAvailability.AVAILABLE
                        else -> FeatureAvailability.UNKNOWN
                    }
                )
                put(
                    RequirementKey.ACCESSIBLE_LIFT,
                    when (accessibilityFeatures["elevator_availability"]) {
                        "AVAILABLE" -> FeatureAvailability.AVAILABLE
                        "UNAVAILABLE" -> FeatureAvailability.UNAVAILABLE
                        else -> if (parsedTags.contains(AccessibilityCategory.LIFTS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
                    }
                )
                put(
                    RequirementKey.ROLL_IN_WASHROOM,
                    when (accessibilityFeatures["accessible_washroom"]) {
                        "AVAILABLE" -> FeatureAvailability.AVAILABLE
                        "UNAVAILABLE" -> FeatureAvailability.UNAVAILABLE
                        else -> if (parsedTags.contains(AccessibilityCategory.ACCESSIBLE_WASHROOMS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
                    }
                )
                put(
                    RequirementKey.WIDE_DOORWAYS_90CM,
                    when (accessibilityFeatures["wide_doorways"]) {
                        "AVAILABLE" -> FeatureAvailability.AVAILABLE
                        "UNAVAILABLE" -> FeatureAvailability.UNAVAILABLE
                        else -> FeatureAvailability.UNKNOWN
                    }
                )
                put(
                    RequirementKey.TACTILE_PAVING_BRAILLE,
                    when {
                        accessibilityFeatures["tactile_pathways"] == "AVAILABLE" ||
                            accessibilityFeatures["braille_signage"] == "AVAILABLE" -> FeatureAvailability.AVAILABLE
                        accessibilityFeatures["tactile_pathways"] == "UNAVAILABLE" &&
                            accessibilityFeatures["braille_signage"] == "UNAVAILABLE" -> FeatureAvailability.UNAVAILABLE
                        else -> FeatureAvailability.UNKNOWN
                    }
                )
            },
            isSampleData = false,
            cityId = com.example.model.SupportedCities.inferCityId(lat, lng),
            city = city,
            state = state,
            pinCode = pinCode,
            contactPhone = contactPhone,
            website = website,
            coverPhotoId = coverPhotoId,
            photoCount = photoCount,
            accessibilityFeatures = accessibilityFeatures.mapValues { (_, raw) ->
                runCatching { FeatureAvailability.valueOf(raw) }.getOrDefault(FeatureAvailability.UNKNOWN)
            },
            potentialBarriersNote = potentialBarriersNote,
            verificationStatus = verificationStatus
        )
    }

    private fun FirestoreCommunityReviewDto.toDomain(): Review {
        return Review(
            id = id,
            placeId = placeId,
            authorName = authorDisplayName,
            authorRole = authorRole,
            timestamp = formatTimestamp(createdAt),
            stepFreeRating = stepFreeRating.coerceIn(1, 5),
            liftsRating = liftsRating.coerceIn(1, 5),
            washroomsRating = washroomsRating.coerceIn(1, 5),
            seatingRating = seatingRating.coerceIn(1, 5),
            wayfindingRating = wayfindingRating.coerceIn(1, 5),
            comment = comment,
            verifiedVisit = true,
            helpfulCount = helpfulCount.coerceAtLeast(0),
            isHelpfulMarkedByMe = false
        )
    }

    private fun FirestoreBarrierReportDto.toDomain(): BarrierReport {
        val status = runCatching { BarrierReportStatus.valueOf(statusName) }.getOrDefault(BarrierReportStatus.ACTIVE)
        val sev = when (severityName) {
            "CRITICAL" -> BarrierSeverity.CRITICAL
            "LOW" -> BarrierSeverity.LOW
            else -> BarrierSeverity.MODERATE
        }
        return BarrierReport(
            id = id,
            placeId = placeId,
            stage = JourneyStageType.fromId(stageId) ?: JourneyStageType.ENTRANCE,
            title = title,
            description = description,
            severity = sev,
            status = status,
            reportedAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            expiresAtMillis = expiresAtMillis,
            timestampLabel = formatTimestamp(createdAt),
            confirmationsCount = confirmationsCount,
            disputesCount = disputesCount,
            isSampleData = false
        )
    }

    private fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Recently synced"
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(date)
    }
}

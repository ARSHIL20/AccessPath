package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityPassport
import com.example.model.AccessibilityProfile
import com.example.model.AiSummary
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageType
import com.example.model.PassportProfile
import com.example.model.Place
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.Review
import com.example.model.SavedVisitPlan
import com.example.model.SensoryProfileDetails
import com.example.model.UserProfile
import com.example.model.VisitChecklistItem
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "bookmarked_places")
data class BookmarkedPlaceEntity(
    @PrimaryKey val placeId: String,
    val bookmarkedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_places")
data class UserPlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val address: String,
    val neighborhood: String,
    val description: String,
    val tagsCsv: String,
    val amenitiesJson: String,
    val openingHours: String,
    val imageDrawableRes: Int,
    val mapX: Float,
    val mapY: Float,
    val lat: Double,
    val lng: Double,
    val sensoryJson: String,
    val requirementsJson: String,
    val createdAtMillis: Long
)

@Entity(tableName = "user_reviews")
data class UserReviewEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val authorName: String,
    val authorRole: String,
    val timestamp: String,
    val stepFreeRating: Int,
    val liftsRating: Int,
    val washroomsRating: Int,
    val seatingRating: Int,
    val wayfindingRating: Int,
    val comment: String,
    val verifiedVisit: Boolean,
    val helpfulCount: Int,
    val isHelpfulMarkedByMe: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "helpful_review_marks")
data class HelpfulReviewMarkEntity(
    @PrimaryKey val reviewId: String,
    val delta: Int,
    val markedByMe: Boolean
)

@Entity(tableName = "barrier_reports")
data class BarrierReportEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val stageId: String,
    val title: String,
    val description: String,
    val severityName: String,
    val statusName: String,
    val reportedAtMillis: Long,
    val expiresAtMillis: Long,
    val timestampLabel: String,
    val confirmationsCount: Int,
    val disputesCount: Int,
    val isSampleData: Boolean
)

@Entity(tableName = "saved_visit_plans")
data class SavedVisitPlanEntity(
    @PrimaryKey val placeId: String,
    val plannedDateLabel: String,
    val notes: String,
    val checklistJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "user_profile_state")
data class UserProfileEntity(
    @PrimaryKey val id: String = "primary_user",
    val fullName: String,
    val email: String,
    val phone: String,
    val location: String,
    val avatarIndex: Int,
    val preferredProfileId: String,
    val bio: String,
    val isEmailVerified: Boolean,
    val reviewsCount: Int,
    val helpfulVotesCount: Int,
    val savedPlacesCount: Int
)

@Entity(tableName = "accessibility_passport_state")
data class AccessibilityPassportEntity(
    @PrimaryKey val id: String = "primary_passport",
    val activeProfileId: String,
    val profilesJson: String,
    val minimizeLocationCollection: Boolean,
    val shareProfileInReviews: Boolean,
    val hidePersonalChecklistNotes: Boolean
)

@Entity(tableName = "cached_ai_summaries")
data class CachedAiSummaryEntity(
    @PrimaryKey val placeId: String,
    val headline: String,
    val overallVerdict: String,
    val strengthsJson: String,
    val cautionsJson: String,
    val practicalTip: String,
    val generatedDate: String,
    val reviewCountAnalyzed: Int,
    val confidenceBadge: String,
    val isCloudAiGenerated: Boolean,
    val profileContextId: String
)

object RoomMappers {

    fun UserPlaceEntity.toDomain(): Place {
        val tags = tagsCsv.split(",")
            .mapNotNull { AccessibilityCategory.fromId(it.trim()) }
            .toSet()

        val amenities = mutableListOf<String>()
        try {
            val arr = JSONArray(amenitiesJson)
            for (i in 0 until arr.length()) amenities.add(arr.getString(i))
        } catch (_: Exception) {
        }

        val sensory = try {
            if (sensoryJson.isBlank()) null
            else {
                val obj = JSONObject(sensoryJson)
                SensoryProfileDetails(
                    noiseLevel = obj.optString("noiseLevel", "Moderate"),
                    lightingCondition = obj.optString("lightingCondition", "Standard"),
                    crowdingLevel = obj.optString("crowdingLevel", "Moderate"),
                    quietSpaceAvailable = if (obj.has("quietSpaceAvailable") && !obj.isNull("quietSpaceAvailable")) {
                        obj.getBoolean("quietSpaceAvailable")
                    } else null,
                    sensoryNotes = obj.optString("sensoryNotes", "")
                )
            }
        } catch (_: Exception) {
            null
        }

        val reqs = mutableMapOf<RequirementKey, FeatureAvailability>()
        try {
            val obj = JSONObject(requirementsJson)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val reqKey = RequirementKey.fromId(k)
                val avail = runCatching { FeatureAvailability.valueOf(obj.getString(k)) }.getOrNull()
                if (reqKey != null && avail != null) {
                    reqs[reqKey] = avail
                }
            }
        } catch (_: Exception) {
        }

        return Place(
            id = id,
            name = name,
            category = category,
            address = address,
            neighborhood = neighborhood,
            description = description,
            supportedTags = tags,
            amenityDetails = amenities,
            openingHours = openingHours,
            imageDrawableRes = imageDrawableRes,
            mapX = mapX,
            mapY = mapY,
            lat = lat,
            lng = lng,
            sensoryDetails = sensory,
            supportedRequirements = reqs,
            isSampleData = false,
            cityId = com.example.model.SupportedCities.inferCityId(lat, lng)
        )
    }

    fun Place.toUserEntity(createdAtMillis: Long = System.currentTimeMillis()): UserPlaceEntity {
        val amenitiesArr = JSONArray().apply { amenityDetails.forEach { put(it) } }
        val sensoryStr = sensoryDetails?.let {
            JSONObject().apply {
                put("noiseLevel", it.noiseLevel)
                put("lightingCondition", it.lightingCondition)
                put("crowdingLevel", it.crowdingLevel)
                put("quietSpaceAvailable", it.quietSpaceAvailable)
                put("sensoryNotes", it.sensoryNotes)
            }.toString()
        } ?: ""

        val reqObj = JSONObject().apply {
            supportedRequirements.forEach { (k, v) -> put(k.id, v.name) }
        }

        return UserPlaceEntity(
            id = id,
            name = name,
            category = category,
            address = address,
            neighborhood = neighborhood,
            description = description,
            tagsCsv = supportedTags.joinToString(",") { it.id },
            amenitiesJson = amenitiesArr.toString(),
            openingHours = openingHours,
            imageDrawableRes = imageDrawableRes,
            mapX = mapX,
            mapY = mapY,
            lat = lat,
            lng = lng,
            sensoryJson = sensoryStr,
            requirementsJson = reqObj.toString(),
            createdAtMillis = createdAtMillis
        )
    }

    fun UserReviewEntity.toDomain(): Review = Review(
        id = id,
        placeId = placeId,
        authorName = authorName,
        authorRole = authorRole,
        timestamp = timestamp,
        stepFreeRating = stepFreeRating,
        liftsRating = liftsRating,
        washroomsRating = washroomsRating,
        seatingRating = seatingRating,
        wayfindingRating = wayfindingRating,
        comment = comment,
        verifiedVisit = verifiedVisit,
        helpfulCount = helpfulCount,
        isHelpfulMarkedByMe = isHelpfulMarkedByMe
    )

    fun Review.toEntity(createdAtMillis: Long = System.currentTimeMillis()): UserReviewEntity =
        UserReviewEntity(
            id = id,
            placeId = placeId,
            authorName = authorName,
            authorRole = authorRole,
            timestamp = timestamp,
            stepFreeRating = stepFreeRating,
            liftsRating = liftsRating,
            washroomsRating = washroomsRating,
            seatingRating = seatingRating,
            wayfindingRating = wayfindingRating,
            comment = comment,
            verifiedVisit = verifiedVisit,
            helpfulCount = helpfulCount,
            isHelpfulMarkedByMe = isHelpfulMarkedByMe,
            createdAtMillis = createdAtMillis
        )

    fun BarrierReportEntity.toDomain(): BarrierReport = BarrierReport(
        id = id,
        placeId = placeId,
        stage = JourneyStageType.fromId(stageId) ?: JourneyStageType.ENTRANCE,
        title = title,
        description = description,
        severity = runCatching { BarrierSeverity.valueOf(severityName) }.getOrDefault(BarrierSeverity.MODERATE),
        status = runCatching { BarrierReportStatus.valueOf(statusName) }.getOrDefault(BarrierReportStatus.ACTIVE),
        reportedAtMillis = reportedAtMillis,
        expiresAtMillis = expiresAtMillis,
        timestampLabel = timestampLabel,
        confirmationsCount = confirmationsCount,
        disputesCount = disputesCount,
        isSampleData = isSampleData
    )

    fun BarrierReport.toEntity(): BarrierReportEntity = BarrierReportEntity(
        id = id,
        placeId = placeId,
        stageId = stage.id,
        title = title,
        description = description,
        severityName = severity.name,
        statusName = status.name,
        reportedAtMillis = reportedAtMillis,
        expiresAtMillis = expiresAtMillis,
        timestampLabel = timestampLabel,
        confirmationsCount = confirmationsCount,
        disputesCount = disputesCount,
        isSampleData = isSampleData
    )

    fun SavedVisitPlanEntity.toDomain(): SavedVisitPlan {
        val items = mutableListOf<VisitChecklistItem>()
        try {
            val arr = JSONArray(checklistJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                items.add(
                    VisitChecklistItem(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        isChecked = obj.optBoolean("isChecked", false)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return SavedVisitPlan(
            placeId = placeId,
            plannedDateLabel = plannedDateLabel,
            notes = notes,
            checklist = items,
            updatedAtMillis = updatedAtMillis
        )
    }

    fun SavedVisitPlan.toEntity(): SavedVisitPlanEntity {
        val arr = JSONArray().apply {
            checklist.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("isChecked", item.isChecked)
                })
            }
        }
        return SavedVisitPlanEntity(
            placeId = placeId,
            plannedDateLabel = plannedDateLabel,
            notes = notes,
            checklistJson = arr.toString(),
            updatedAtMillis = updatedAtMillis
        )
    }

    fun UserProfileEntity.toDomain(): UserProfile {
        val profile = AccessibilityProfile.entries.find { it.id == preferredProfileId }
            ?: AccessibilityProfile.WHEELCHAIR
        return UserProfile(
            id = id,
            fullName = fullName,
            email = email,
            phone = phone,
            location = location,
            avatarIndex = avatarIndex,
            preferredProfile = profile,
            bio = bio,
            isEmailVerified = isEmailVerified,
            reviewsCount = reviewsCount,
            helpfulVotesCount = helpfulVotesCount,
            savedPlacesCount = savedPlacesCount
        )
    }

    fun UserProfile.toEntity(): UserProfileEntity = UserProfileEntity(
        id = "primary_user",
        fullName = fullName,
        email = email,
        phone = phone,
        location = location,
        avatarIndex = avatarIndex,
        preferredProfileId = preferredProfile.id,
        bio = bio,
        isEmailVerified = isEmailVerified,
        reviewsCount = reviewsCount,
        helpfulVotesCount = helpfulVotesCount,
        savedPlacesCount = savedPlacesCount
    )

    fun AccessibilityPassportEntity.toDomain(): AccessibilityPassport {
        val profiles = mutableListOf<PassportProfile>()
        try {
            val arr = JSONArray(profilesJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val baseId = obj.optString("baseProfileId", AccessibilityProfile.WHEELCHAIR.id)
                val base = AccessibilityProfile.entries.find { it.id == baseId } ?: AccessibilityProfile.WHEELCHAIR
                val essentials = mutableSetOf<RequirementKey>()
                val essArr = obj.optJSONArray("essentialRequirements")
                if (essArr != null) {
                    for (j in 0 until essArr.length()) {
                        RequirementKey.fromId(essArr.getString(j))?.let { essentials.add(it) }
                    }
                }
                val preferred = mutableSetOf<RequirementKey>()
                val prefArr = obj.optJSONArray("preferredRequirements")
                if (prefArr != null) {
                    for (j in 0 until prefArr.length()) {
                        RequirementKey.fromId(prefArr.getString(j))?.let { preferred.add(it) }
                    }
                }
                profiles.add(
                    PassportProfile(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        baseProfile = base,
                        essentialRequirements = essentials,
                        preferredRequirements = preferred
                    )
                )
            }
        } catch (_: Exception) {
        }

        val resolvedProfiles = profiles.ifEmpty {
            com.example.model.DefaultPassports.initialPassport.profiles
        }
        return AccessibilityPassport(
            activeProfileId = activeProfileId,
            profiles = resolvedProfiles,
            privacy = PrivacyPreferences(
                minimizeLocationCollection = minimizeLocationCollection,
                shareProfileInReviews = shareProfileInReviews,
                hidePersonalChecklistNotes = hidePersonalChecklistNotes
            )
        )
    }

    fun AccessibilityPassport.toEntity(): AccessibilityPassportEntity {
        val arr = JSONArray().apply {
            profiles.forEach { profile ->
                put(JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("baseProfileId", profile.baseProfile.id)
                    put("essentialRequirements", JSONArray().apply {
                        profile.essentialRequirements.forEach { put(it.id) }
                    })
                    put("preferredRequirements", JSONArray().apply {
                        profile.preferredRequirements.forEach { put(it.id) }
                    })
                })
            }
        }
        return AccessibilityPassportEntity(
            id = "primary_passport",
            activeProfileId = activeProfileId,
            profilesJson = arr.toString(),
            minimizeLocationCollection = privacy.minimizeLocationCollection,
            shareProfileInReviews = privacy.shareProfileInReviews,
            hidePersonalChecklistNotes = privacy.hidePersonalChecklistNotes
        )
    }

    fun CachedAiSummaryEntity.toDomain(): AiSummary {
        val strengths = mutableListOf<String>()
        val cautions = mutableListOf<String>()
        try {
            val sArr = JSONArray(strengthsJson)
            for (i in 0 until sArr.length()) strengths.add(sArr.getString(i))
            val cArr = JSONArray(cautionsJson)
            for (i in 0 until cArr.length()) cautions.add(cArr.getString(i))
        } catch (_: Exception) {
        }
        return AiSummary(
            placeId = placeId,
            headline = headline,
            overallVerdict = overallVerdict,
            strengths = strengths,
            cautions = cautions,
            practicalTip = practicalTip,
            generatedDate = generatedDate,
            reviewCountAnalyzed = reviewCountAnalyzed,
            confidenceBadge = confidenceBadge,
            isCloudAiGenerated = isCloudAiGenerated,
            profileContextId = profileContextId
        )
    }

    fun AiSummary.toEntity(): CachedAiSummaryEntity {
        val sArr = JSONArray().apply { strengths.forEach { put(it) } }
        val cArr = JSONArray().apply { cautions.forEach { put(it) } }
        return CachedAiSummaryEntity(
            placeId = placeId,
            headline = headline,
            overallVerdict = overallVerdict,
            strengthsJson = sArr.toString(),
            cautionsJson = cArr.toString(),
            practicalTip = practicalTip,
            generatedDate = generatedDate,
            reviewCountAnalyzed = reviewCountAnalyzed,
            confidenceBadge = confidenceBadge,
            isCloudAiGenerated = isCloudAiGenerated,
            profileContextId = profileContextId
        )
    }
}

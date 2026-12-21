package com.example.model

import android.net.Uri
import androidx.annotation.DrawableRes
import java.util.UUID

/**
 * 12 standardized accessibility photo categories for venue contributions.
 */
enum class PhotoCategory(val id: String, val label: String) {
    MAIN_ENTRANCE("main_entrance", "Main Entrance"),
    WHEELCHAIR_RAMP("wheelchair_ramp", "Wheelchair Ramp"),
    ELEVATOR("elevator", "Elevator"),
    ACCESSIBLE_WASHROOM("accessible_washroom", "Accessible Washroom"),
    PARKING_AREA("parking_area", "Parking Area"),
    INDOOR_ACCESSIBILITY("indoor_accessibility", "Indoor Accessibility"),
    OUTDOOR_PATHWAY("outdoor_pathway", "Outdoor Pathway"),
    STAIRS("stairs", "Stairs"),
    SEATING_AREA("seating_area", "Seating Area"),
    ACCESSIBILITY_BARRIER("accessibility_barrier", "Accessibility Barrier"),
    GENERAL_VENUE_PHOTO("general_venue_photo", "General Venue Photo"),
    OTHER("other", "Other");

    companion object {
        fun fromId(id: String): PhotoCategory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.label.equals(id, ignoreCase = true) }
                ?: GENERAL_VENUE_PHOTO
    }
}

/**
 * 15 standardized venue categories for Add Venue.
 */
val VENUE_CATEGORIES: List<String> = listOf(
    "Hospital",
    "Pharmacy",
    "Restaurant",
    "Cafe",
    "Shopping Mall",
    "Educational Institution",
    "Government Office",
    "Railway Station",
    "Bus Station",
    "Hotel",
    "Public Park",
    "Tourist Attraction",
    "ATM and Bank",
    "Public Washroom",
    "Other"
)

/**
 * 15 accessibility features contributors can report with tri-state values:
 * Available, Not Available, or Unknown (always defaults to Unknown).
 */
data class AddVenueAccessibilityFeature(
    val id: String,
    val label: String,
    val mappedCategory: AccessibilityCategory? = null,
    val mappedRequirement: RequirementKey? = null
)

val ADD_VENUE_ACCESSIBILITY_FEATURES: List<AddVenueAccessibilityFeature> = listOf(
    AddVenueAccessibilityFeature(
        id = "wheelchair_accessible_entrance",
        label = "Wheelchair-accessible entrance",
        mappedCategory = AccessibilityCategory.STEP_FREE,
        mappedRequirement = RequirementKey.STEP_FREE_ENTRY
    ),
    AddVenueAccessibilityFeature(
        id = "ramp_availability",
        label = "Ramp availability",
        mappedCategory = AccessibilityCategory.STEP_FREE
    ),
    AddVenueAccessibilityFeature(
        id = "elevator_availability",
        label = "Elevator availability",
        mappedCategory = AccessibilityCategory.LIFTS,
        mappedRequirement = RequirementKey.ACCESSIBLE_LIFT
    ),
    AddVenueAccessibilityFeature(
        id = "accessible_washroom",
        label = "Accessible washroom",
        mappedCategory = AccessibilityCategory.ACCESSIBLE_WASHROOMS,
        mappedRequirement = RequirementKey.ROLL_IN_WASHROOM
    ),
    AddVenueAccessibilityFeature(
        id = "accessible_parking",
        label = "Accessible parking"
    ),
    AddVenueAccessibilityFeature(
        id = "step_free_entrance",
        label = "Step-free entrance",
        mappedCategory = AccessibilityCategory.STEP_FREE,
        mappedRequirement = RequirementKey.STEP_FREE_ENTRY
    ),
    AddVenueAccessibilityFeature(
        id = "wide_doorways",
        label = "Wide doorways",
        mappedRequirement = RequirementKey.WIDE_DOORWAYS_90CM
    ),
    AddVenueAccessibilityFeature(
        id = "handrails",
        label = "Handrails"
    ),
    AddVenueAccessibilityFeature(
        id = "tactile_pathways",
        label = "Tactile pathways",
        mappedCategory = AccessibilityCategory.WAYFINDING,
        mappedRequirement = RequirementKey.TACTILE_PAVING_BRAILLE
    ),
    AddVenueAccessibilityFeature(
        id = "braille_signage",
        label = "Braille signage",
        mappedCategory = AccessibilityCategory.WAYFINDING,
        mappedRequirement = RequirementKey.TACTILE_PAVING_BRAILLE
    ),
    AddVenueAccessibilityFeature(
        id = "seating_availability",
        label = "Seating availability",
        mappedCategory = AccessibilityCategory.SEATING
    ),
    AddVenueAccessibilityFeature(
        id = "automatic_doors",
        label = "Automatic doors"
    ),
    AddVenueAccessibilityFeature(
        id = "accessible_pathways",
        label = "Accessible pathways",
        mappedCategory = AccessibilityCategory.STEP_FREE
    ),
    AddVenueAccessibilityFeature(
        id = "assistance_availability",
        label = "Assistance availability"
    ),
    AddVenueAccessibilityFeature(
        id = "potential_accessibility_barriers",
        label = "Potential accessibility barriers"
    )
)

fun defaultAddVenueFeatureStates(): Map<String, FeatureAvailability> =
    ADD_VENUE_ACCESSIBILITY_FEATURES.associate { it.id to FeatureAvailability.UNKNOWN }

enum class PhotoModerationStatus(val id: String) {
    PENDING("pending"),
    APPROVED("approved"),
    FLAGGED("flagged");

    companion object {
        fun fromId(id: String): PhotoModerationStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: APPROVED
    }
}

/**
 * Metadata for an uploaded venue photograph stored in Firebase Storage & Firestore.
 */
data class VenuePhoto(
    val id: String,
    val venueId: String,
    val storagePath: String,
    val thumbnailStoragePath: String = "",
    val downloadUrl: String,
    val thumbnailUrl: String = "",
    val category: PhotoCategory = PhotoCategory.GENERAL_VENUE_PHOTO,
    val description: String = "",
    val uploadedBy: String = "",
    val uploaderName: String = "",
    val uploadedAtMillis: Long = 0L,
    val uploadedDateLabel: String = "",
    val displayOrder: Int = 0,
    val isCover: Boolean = false,
    val contentHash: String = "",
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val fileSizeBytes: Long = 0L,
    val moderationStatus: PhotoModerationStatus = PhotoModerationStatus.PENDING
)

/**
 * Unified item consumed by VenueImageCarousel and PhotoGalleryScreen so both
 * cloud-uploaded URLs and existing local drawable assets render seamlessly.
 */
data class CarouselPhotoItem(
    val id: String,
    val imageUrl: String? = null,
    val thumbnailUrl: String? = null,
    @DrawableRes val drawableRes: Int? = null,
    val category: PhotoCategory = PhotoCategory.GENERAL_VENUE_PHOTO,
    val description: String = "",
    val uploadedDateLabel: String = "",
    val isCover: Boolean = false,
    val isRemote: Boolean = false,
    val remotePhoto: VenuePhoto? = null
)

enum class PhotoUploadStatus {
    PENDING,
    VALIDATING,
    UPLOADING,
    SAVING_METADATA,
    UPLOADED,
    FAILED,
    CANCELLED
}

/**
 * Client-side draft photo waiting to be uploaded (Add Venue or Add Photos flow).
 */
data class PendingPhotoUpload(
    val localId: String = "draft_${UUID.randomUUID().toString().replace("-", "").take(12)}",
    val uri: Uri,
    val category: PhotoCategory = PhotoCategory.MAIN_ENTRANCE,
    val description: String = "",
    val isCover: Boolean = false,
    val status: PhotoUploadStatus = PhotoUploadStatus.PENDING,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val uploadedPhoto: VenuePhoto? = null
)

data class AddVenueFormPayload(
    val name: String,
    val category: String,
    val address: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val description: String,
    val openingHours: String,
    val contactPhone: String,
    val website: String,
    val lat: Double,
    val lng: Double,
    val featureStates: Map<String, FeatureAvailability>,
    val barrierNotes: String = "",
    val pendingPhotos: List<PendingPhotoUpload> = emptyList()
)

object VenuePhotoLimits {
    const val MAX_PHOTOS_PER_BATCH = 10
    const val MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L // 10 MB
    const val FULL_IMAGE_MAX_DIM_PX = 1600
    const val THUMB_IMAGE_MAX_DIM_PX = 640
    const val FULL_WEBP_QUALITY = 82
    const val THUMB_WEBP_QUALITY = 78
}

/**
 * Backward-compatible merge of remote Firestore/Storage photos and existing
 * bundled drawable photos. Cover photo appears first; duplicate IDs/URLs removed.
 */
fun Place.resolveCarouselPhotos(remotePhotos: List<VenuePhoto>): List<CarouselPhotoItem> {
    val activeRemote = remotePhotos
        .filter { it.moderationStatus != PhotoModerationStatus.FLAGGED && it.downloadUrl.isNotBlank() }
        .sortedWith(
            compareByDescending<VenuePhoto> { it.isCover || it.id == coverPhotoId }
                .thenBy { it.displayOrder }
                .thenByDescending { it.uploadedAtMillis }
        )
        .distinctBy { it.downloadUrl }

    val remoteItems = activeRemote.map { photo ->
        CarouselPhotoItem(
            id = photo.id,
            imageUrl = photo.downloadUrl,
            thumbnailUrl = photo.thumbnailUrl.ifBlank { photo.downloadUrl },
            drawableRes = null,
            category = photo.category,
            description = photo.description,
            uploadedDateLabel = photo.uploadedDateLabel,
            isCover = photo.isCover || photo.id == coverPhotoId,
            isRemote = true,
            remotePhoto = photo
        )
    }

    // For real community-submitted venues without remote photos yet, show empty state honestly
    // instead of faking generic stock photos when none were uploaded.
    if (!isSampleData && remoteItems.isEmpty() && imageDrawableRes == 0 && galleryImages.isEmpty()) {
        return emptyList()
    }

    val drawableIds = buildList {
        if (galleryImages.isNotEmpty()) {
            addAll(galleryImages)
        } else if (isSampleData || imageDrawableRes != 0) {
            addAll(resolveImagesList())
        }
    }.distinct()

    val drawableItems = drawableIds.mapIndexed { idx, resId ->
        val defaultCategory = when (idx) {
            0 -> PhotoCategory.MAIN_ENTRANCE
            1 -> PhotoCategory.INDOOR_ACCESSIBILITY
            else -> PhotoCategory.OUTDOOR_PATHWAY
        }
        val defaultDesc = when (idx) {
            0 -> "$name — primary access view (sample preview)"
            1 -> "$name — interior pathways and seating view (sample preview)"
            else -> "$name — surrounding approach view (sample preview)"
        }
        CarouselPhotoItem(
            id = "${id}_drawable_$resId",
            drawableRes = resId,
            category = defaultCategory,
            description = defaultDesc,
            uploadedDateLabel = "Bundled preview",
            isCover = idx == 0 && remoteItems.isEmpty(),
            isRemote = false
        )
    }

    // Remote community photos come first (respecting user cover selection), followed by any bundled previews
    return (remoteItems + drawableItems).distinctBy { it.imageUrl ?: it.drawableRes?.toString() ?: it.id }
}

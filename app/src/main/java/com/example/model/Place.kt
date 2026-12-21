package com.example.model

import com.example.R

data class Place(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val neighborhood: String,
    val description: String,
    val supportedTags: Set<AccessibilityCategory>,
    val amenityDetails: List<String>,
    val openingHours: String,
    val imageDrawableRes: Int = 0,
    val galleryImages: List<Int> = emptyList(),
    val isBookmarked: Boolean = false,
    val mapX: Float = 0.5f,
    val mapY: Float = 0.5f,
    val lat: Double = 37.7749,
    val lng: Double = -122.4194,
    val sensoryDetails: SensoryProfileDetails? = null,
    val journeyStages: List<JourneyStageInfo> = emptyList(),
    val supportedRequirements: Map<RequirementKey, FeatureAvailability> = emptyMap(),
    val isSampleData: Boolean = true,
    val cityId: String = "san_francisco",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val contactPhone: String = "",
    val website: String = "",
    val coverPhotoId: String = "",
    val photoCount: Int = 0,
    val accessibilityFeatures: Map<String, FeatureAvailability> = emptyMap(),
    val potentialBarriersNote: String = "",
    val verificationStatus: String = "unverified"
)

enum class AccessibilityProfile(
    val id: String,
    val title: String,
    val shortName: String,
    val description: String
) {
    GENERAL("general", "General View", "General", "Standard overall accessibility score"),
    WHEELCHAIR("wheelchair", "Wheelchair User", "Wheelchair", "Weighted on step-free ramps, 90cm doors, lifts & roll-in washrooms"),
    WALKER_CANE("walker_cane", "Senior / Walker / Cane", "Walker/Cane", "Weighted on rest seating & low-incline walkways"),
    LOW_VISION("low_vision", "Low Vision / Blind", "Vision", "Weighted on tactile paving, Braille & audio cues"),
    DEAF_HARD_OF_HEARING("deaf_hoh", "Deaf / Hard of Hearing", "Deaf/HoH", "Weighted on hearing loops, captions & visual signage"),
    SENSORY("sensory", "Sensory / Neurodivergent", "Sensory", "Weighted on quiet spaces, lighting & predictable layouts"),
    STROLLER("stroller", "Parent with Stroller", "Stroller", "Weighted on wide aisles, lifts & family changing spaces")
}

data class PlaceWithStats(
    val place: Place,
    val reviews: List<Review>,
    val overallScore: Float,
    val stepFreeScore: Float,
    val liftsScore: Float,
    val washroomsScore: Float,
    val seatingScore: Float,
    val wayfindingScore: Float,
    val reviewCount: Int,
    val aiSummary: AiSummary? = null,
    val barrierReports: List<BarrierReport> = emptyList(),
    val canIVisit: CanIVisitAssessment? = null,
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.MODERATE,
    val visitPlan: SavedVisitPlan? = null
) {
    val activeBarriers: List<BarrierReport>
        get() = barrierReports.filter { it.isCurrentlyOpen && !it.isExpiredAt(System.currentTimeMillis()) }

    val scoreBadgeLabel: String
        get() = when {
            overallScore >= 4.6f -> "Exceptional Access"
            overallScore >= 4.0f -> "Highly Accessible"
            overallScore >= 3.2f -> "Moderate Access"
            overallScore >= 2.0f -> "Barriers Present"
            else -> "Needs Improvement"
        }

    val scoreLevel: ScoreLevel
        get() = when {
            overallScore >= 4.5f -> ScoreLevel.EXCELLENT
            overallScore >= 3.8f -> ScoreLevel.GOOD
            overallScore >= 2.8f -> ScoreLevel.MODERATE
            else -> ScoreLevel.CHALLENGING
        }

    fun categoryScore(category: AccessibilityCategory): Float {
        return when (category) {
            AccessibilityCategory.STEP_FREE -> stepFreeScore
            AccessibilityCategory.LIFTS -> liftsScore
            AccessibilityCategory.ACCESSIBLE_WASHROOMS -> washroomsScore
            AccessibilityCategory.SEATING -> seatingScore
            AccessibilityCategory.WAYFINDING -> wayfindingScore
        }
    }

    fun personalizedScore(profile: AccessibilityProfile): Float {
        return when (profile) {
            AccessibilityProfile.GENERAL -> overallScore
            AccessibilityProfile.WHEELCHAIR -> (stepFreeScore * 0.45f + liftsScore * 0.35f + washroomsScore * 0.20f)
            AccessibilityProfile.WALKER_CANE -> (seatingScore * 0.40f + stepFreeScore * 0.35f + liftsScore * 0.25f)
            AccessibilityProfile.LOW_VISION -> (wayfindingScore * 0.50f + stepFreeScore * 0.30f + seatingScore * 0.20f)
            AccessibilityProfile.DEAF_HARD_OF_HEARING -> {
                val loopBonus = if (place.supportedRequirements[RequirementKey.HEARING_LOOP] == FeatureAvailability.AVAILABLE) 0.25f else 0f
                (wayfindingScore * 0.65f + seatingScore * 0.20f + stepFreeScore * 0.15f + loopBonus).coerceAtMost(5.0f)
            }
            AccessibilityProfile.SENSORY -> (seatingScore * 0.40f + wayfindingScore * 0.40f + washroomsScore * 0.20f)
            AccessibilityProfile.STROLLER -> (stepFreeScore * 0.40f + liftsScore * 0.35f + washroomsScore * 0.25f)
        }
    }

    fun personalizedScoreLevel(profile: AccessibilityProfile): ScoreLevel {
        if (canIVisit?.status == SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS) {
            return ScoreLevel.CHALLENGING
        }
        val score = personalizedScore(profile)
        return when {
            score >= 4.5f -> ScoreLevel.EXCELLENT
            score >= 3.8f -> ScoreLevel.GOOD
            score >= 2.8f -> ScoreLevel.MODERATE
            else -> ScoreLevel.CHALLENGING
        }
    }

    fun personalizedBadgeLabel(profile: AccessibilityProfile): String {
        if (canIVisit?.status == SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS) {
            return "Essential Barrier"
        }
        val score = personalizedScore(profile)
        return when {
            score >= 4.6f -> "Exceptional Fit"
            score >= 4.0f -> "Strongly Accessible"
            score >= 3.2f -> "Moderate Barriers"
            else -> "Significant Obstacles"
        }
    }

    fun personalizedInsight(profile: AccessibilityProfile): String {
        canIVisit?.let { assessment ->
            if (assessment.status == SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS) {
                return assessment.headline
            }
        }
        return personalizedReasonLine(profile)
    }

    fun personalizedReasonLine(profile: AccessibilityProfile): String {
        return when (profile) {
            AccessibilityProfile.GENERAL -> {
                if (overallScore >= 4.5f) "Step-free paths, accessible restrooms, and clear wayfinding noted."
                else if (overallScore >= 3.8f) "Dependable step-free access in primary zones with minor caveats."
                else "Sample reviews note partial barriers or historic layout limits."
            }
            AccessibilityProfile.WHEELCHAIR -> {
                if (stepFreeScore >= 4.5f && liftsScore >= 4.0f)
                    "Level barrier-free entrances, spacious lifts, and wide clearances."
                else if (stepFreeScore < 3.8f)
                    "Step or threshold barriers noted; verify alternate ramp entrance."
                else
                    "Ramps and lifts available; lift wait times vary during peak hours."
            }
            AccessibilityProfile.WALKER_CANE -> {
                if (seatingScore >= 4.2f)
                    "Rest benches at regular intervals and gentle-grade walkways."
                else
                    "Longer corridors between rest seats; plan brief pause stops."
            }
            AccessibilityProfile.LOW_VISION -> {
                if (wayfindingScore >= 4.2f)
                    "Tactile ground guidance strips, audible cues, and Braille signage."
                else
                    "Moderate signage contrast; reception offers orientation assistance."
            }
            AccessibilityProfile.DEAF_HARD_OF_HEARING -> {
                val hasLoop = place.supportedRequirements[RequirementKey.HEARING_LOOP] == FeatureAvailability.AVAILABLE
                if (hasLoop) "Hearing loop or caption receiver available alongside visual signage."
                else "Visual signage available; check reception for written guidance."
            }
            AccessibilityProfile.SENSORY -> {
                val quiet = place.sensoryDetails?.quietSpaceAvailable == true
                if (quiet) "Quiet low-sensory rest zone available (${place.sensoryDetails?.noiseLevel ?: "Calm"})."
                else "Acoustics can be lively during peak hours (${place.sensoryDetails?.crowdingLevel ?: "Moderate"})."
            }
            AccessibilityProfile.STROLLER -> {
                if (place.supportedRequirements[RequirementKey.FAMILY_CHANGING_SPACE] == FeatureAvailability.AVAILABLE)
                    "Wide aisles, elevator access, and family changing facilities."
                else if (stepFreeScore >= 4.2f)
                    "Wide automatic doors and level pathways for double strollers."
                else
                    "Compact entry gates; ask staff for wide side-gate access."
            }
        }
    }
}

enum class ScoreLevel {
    EXCELLENT,
    GOOD,
    MODERATE,
    CHALLENGING
}

fun Place.resolveImageRes(): Int {
    if (imageDrawableRes != 0) return imageDrawableRes
    return when {
        category.contains("Transit", ignoreCase = true) || category.contains("Terminal", ignoreCase = true) || category.contains("Station", ignoreCase = true) ->
            R.drawable.img_transit_hub_1791713415968
        category.contains("Museum", ignoreCase = true) || category.contains("Art", ignoreCase = true) || category.contains("Gallery", ignoreCase = true) ->
            R.drawable.img_art_museum_1791713436963
        category.contains("Park", ignoreCase = true) || category.contains("Garden", ignoreCase = true) || category.contains("Waterfront", ignoreCase = true) || category.contains("Shoreline", ignoreCase = true) ->
            R.drawable.img_waterfront_park_1791713462668
        category.contains("Library", ignoreCase = true) || category.contains("Science", ignoreCase = true) || category.contains("Planetarium", ignoreCase = true) ->
            R.drawable.img_public_library_1791713499087
        category.contains("Market", ignoreCase = true) || category.contains("Arcade", ignoreCase = true) || category.contains("Civic", ignoreCase = true) || category.contains("Hall", ignoreCase = true) ->
            R.drawable.img_historic_arcade_1791716947902
        category.contains("Health", ignoreCase = true) || category.contains("Medical", ignoreCase = true) || category.contains("Hospital", ignoreCase = true) || category.contains("Campus", ignoreCase = true) ->
            R.drawable.img_hospital_pavilion_1791716977552
        category.contains("Symphony", ignoreCase = true) || category.contains("Cinema", ignoreCase = true) || category.contains("Theater", ignoreCase = true) || category.contains("Concert", ignoreCase = true) ->
            R.drawable.img_symphony_hall_1791717005320
        category.contains("Sport", ignoreCase = true) || category.contains("Recreation", ignoreCase = true) || category.contains("Gym", ignoreCase = true) || category.contains("Pool", ignoreCase = true) ->
            R.drawable.img_sports_complex_1791717038248
        category.contains("Botanical", ignoreCase = true) || category.contains("Conservatory", ignoreCase = true) ->
            R.drawable.img_botanical_garden_1791719288905
        category.contains("Ferry", ignoreCase = true) || category.contains("Pier", ignoreCase = true) ->
            R.drawable.img_ferry_pier_1791719313054
        else -> R.drawable.img_historic_arcade_1791716947902
    }
}

fun Place.resolveImagesList(): List<Int> {
    if (galleryImages.size >= 3) return galleryImages.take(3)
    val primary = resolveImageRes()
    val second = when (primary) {
        R.drawable.img_transit_hub_1791713415968 -> R.drawable.img_historic_arcade_1791716947902
        R.drawable.img_art_museum_1791713436963 -> R.drawable.img_symphony_hall_1791717005320
        R.drawable.img_waterfront_park_1791713462668 -> R.drawable.img_ferry_pier_1791719313054
        R.drawable.img_public_library_1791713499087 -> R.drawable.img_art_museum_1791713436963
        R.drawable.img_historic_arcade_1791716947902 -> R.drawable.img_public_library_1791713499087
        R.drawable.img_hospital_pavilion_1791716977552 -> R.drawable.img_botanical_garden_1791719288905
        R.drawable.img_symphony_hall_1791717005320 -> R.drawable.img_art_museum_1791713436963
        R.drawable.img_sports_complex_1791717038248 -> R.drawable.img_waterfront_park_1791713462668
        R.drawable.img_botanical_garden_1791719288905 -> R.drawable.img_waterfront_park_1791713462668
        R.drawable.img_ferry_pier_1791719313054 -> R.drawable.img_transit_hub_1791713415968
        else -> R.drawable.img_botanical_garden_1791719288905
    }
    val third = when (primary) {
        R.drawable.img_transit_hub_1791713415968 -> R.drawable.img_ferry_pier_1791719313054
        R.drawable.img_art_museum_1791713436963 -> R.drawable.img_historic_arcade_1791716947902
        R.drawable.img_waterfront_park_1791713462668 -> R.drawable.img_botanical_garden_1791719288905
        R.drawable.img_public_library_1791713499087 -> R.drawable.img_symphony_hall_1791717005320
        R.drawable.img_historic_arcade_1791716947902 -> R.drawable.img_ferry_pier_1791719313054
        R.drawable.img_hospital_pavilion_1791716977552 -> R.drawable.img_sports_complex_1791717038248
        R.drawable.img_symphony_hall_1791717005320 -> R.drawable.img_historic_arcade_1791716947902
        R.drawable.img_sports_complex_1791717038248 -> R.drawable.img_hospital_pavilion_1791716977552
        R.drawable.img_botanical_garden_1791719288905 -> R.drawable.img_public_library_1791713499087
        R.drawable.img_ferry_pier_1791719313054 -> R.drawable.img_waterfront_park_1791713462668
        else -> R.drawable.img_historic_arcade_1791716947902
    }
    return listOf(primary, second, third)
}

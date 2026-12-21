package com.example.model

enum class SuitabilityStatus(val label: String) {
    SUITABLE("Suitable for selected requirements"),
    PARTIALLY_SUITABLE("Partially suitable"),
    DOES_NOT_MEET_ESSENTIALS("Does not meet essential requirements"),
    INSUFFICIENT_INFO("Insufficient information")
}

data class RequirementAssessment(
    val requirement: RequirementKey,
    val isEssential: Boolean,
    val availability: FeatureAvailability,
    val evidence: String
)

data class CanIVisitAssessment(
    val status: SuitabilityStatus,
    val headline: String,
    val explanation: String,
    val essentialChecks: List<RequirementAssessment>,
    val preferredChecks: List<RequirementAssessment>,
    val activeAlertsCount: Int,
    val confidenceLevel: ConfidenceLevel,
    val confidenceReason: String,
    val matchPercentage: Int? = null,
    val evidenceCoveragePercent: Int = 0,
    val freshnessLabel: String = "Recently updated"
)

data class SmartAlternative(
    val placeStats: PlaceWithStats,
    val reason: String
)

/**
 * Deterministic evidence-based AccessMatch suitability assessment engine.
 * - Evaluates essential requirements BEFORE optional preferences.
 * - Never allows a high average score to mask a critical barrier.
 * - Displays a match percentage ONLY when evidence coverage >= 50% and essentials do not fail.
 * - Distinguishes AVAILABLE, UNAVAILABLE, UNKNOWN, TEMPORARILY_UNAVAILABLE, and NOT_APPLICABLE.
 * - Explains every decision solely using actual venue evidence and open barrier reports.
 */
object CanIVisitEngine {

    fun evaluate(
        place: Place,
        reviews: List<Review>,
        barrierReports: List<BarrierReport>,
        passportProfile: PassportProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): CanIVisitAssessment {
        val openBarriers = barrierReports.filter {
            it.isCurrentlyOpen && !it.isExpiredAt(nowMillis)
        }

        val essentialChecks = passportProfile.essentialRequirements.map { req ->
            assessRequirement(req, isEssential = true, place = place, openBarriers = openBarriers)
        }

        val preferredChecks = passportProfile.preferredRequirements
            .filterNot { passportProfile.essentialRequirements.contains(it) }
            .map { req ->
                assessRequirement(req, isEssential = false, place = place, openBarriers = openBarriers)
            }

        val confidence = computeConfidence(place, reviews, openBarriers)
        val allChecks = essentialChecks + preferredChecks
        val documentedChecks = allChecks.count { it.availability != FeatureAvailability.UNKNOWN }
        val knownStages = place.journeyStages.count { it.availability != FeatureAvailability.UNKNOWN }
        val totalCheckRatio = if (allChecks.isNotEmpty()) {
            (documentedChecks * 100) / allChecks.size
        } else {
            (knownStages * 100) / 7
        }
        val stageCoverage = (knownStages * 100) / 7
        val evidenceCoveragePercent = ((totalCheckRatio + stageCoverage) / 2).coerceIn(0, 100)
        val freshnessLabel = computeFreshnessLabel(place, reviews, openBarriers)

        // 1. Evaluate essential requirements first
        val failedEssentials = essentialChecks.filter {
            it.availability == FeatureAvailability.UNAVAILABLE ||
                    it.availability == FeatureAvailability.TEMPORARILY_UNAVAILABLE
        }
        val unknownEssentials = essentialChecks.filter {
            it.availability == FeatureAvailability.UNKNOWN
        }

        val failedPreferred = preferredChecks.filter {
            it.availability == FeatureAvailability.UNAVAILABLE ||
                    it.availability == FeatureAvailability.TEMPORARILY_UNAVAILABLE
        }
        val unknownPreferred = preferredChecks.filter {
            it.availability == FeatureAvailability.UNKNOWN
        }

        val (status, headline, explanation) = when {
            failedEssentials.isNotEmpty() -> {
                val isTemp = failedEssentials.all { it.availability == FeatureAvailability.TEMPORARILY_UNAVAILABLE }
                Triple(
                    SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS,
                    if (isTemp) "Temporary barrier affects essential access" else "Essential requirement not met",
                    buildString {
                        append("${failedEssentials.size} essential requirement(s) ")
                        append(if (isTemp) "are temporarily unavailable: " else "cannot be confirmed as accessible: ")
                        append(failedEssentials.joinToString("; ") { "${it.requirement.label} (${it.evidence})" })
                        append(". Overall venue rating does not override this barrier.")
                    }
                )
            }

            essentialChecks.isEmpty() && preferredChecks.isEmpty() -> {
                Triple(
                    SuitabilityStatus.INSUFFICIENT_INFO,
                    "No requirements selected",
                    "Select essential or preferred requirements in your Profile preferences to evaluate this venue."
                )
            }

            unknownEssentials.isNotEmpty() -> {
                Triple(
                    SuitabilityStatus.INSUFFICIENT_INFO,
                    "Missing evidence for essential requirements",
                    "Cannot confirm ${unknownEssentials.joinToString(", ") { it.requirement.label }} from current venue records."
                )
            }

            failedPreferred.isNotEmpty() || unknownPreferred.isNotEmpty() -> {
                val caveats = (failedPreferred + unknownPreferred).joinToString(", ") {
                    "${it.requirement.label} (${it.availability.label.lowercase()})"
                }
                Triple(
                    SuitabilityStatus.PARTIALLY_SUITABLE,
                    "Essentials met with optional caveats",
                    "All essential requirements are verified, though preferred options need attention: $caveats."
                )
            }

            else -> {
                Triple(
                    SuitabilityStatus.SUITABLE,
                    "Meets all selected requirements",
                    "Verified venue evidence supports all ${essentialChecks.size} essential and ${preferredChecks.size} preferred requirements for ${passportProfile.name}."
                )
            }
        }

        // Strict threshold: show percentage ONLY when essentials pass and evidence coverage >= 50%
        val matchPercentage: Int? = if (
            (status == SuitabilityStatus.SUITABLE || status == SuitabilityStatus.PARTIALLY_SUITABLE) &&
            evidenceCoveragePercent >= 50 &&
            allChecks.isNotEmpty()
        ) {
            val earned = essentialChecks.sumOf { check ->
                when (check.availability) {
                    FeatureAvailability.AVAILABLE, FeatureAvailability.NOT_APPLICABLE -> 2.0
                    else -> 0.0
                }
            } + preferredChecks.sumOf { check ->
                when (check.availability) {
                    FeatureAvailability.AVAILABLE, FeatureAvailability.NOT_APPLICABLE -> 1.0
                    FeatureAvailability.UNKNOWN -> 0.25
                    else -> 0.0
                }
            }
            val possible = (essentialChecks.size * 2.0) + (preferredChecks.size * 1.0)
            if (possible > 0.0) ((earned / possible) * 100.0).toInt().coerceIn(50, 100) else null
        } else {
            null
        }

        return CanIVisitAssessment(
            status = status,
            headline = headline,
            explanation = explanation,
            essentialChecks = essentialChecks,
            preferredChecks = preferredChecks,
            activeAlertsCount = openBarriers.size,
            confidenceLevel = confidence.first,
            confidenceReason = confidence.second,
            matchPercentage = matchPercentage,
            evidenceCoveragePercent = evidenceCoveragePercent,
            freshnessLabel = freshnessLabel
        )
    }

    fun computeFreshnessLabel(
        place: Place,
        reviews: List<Review>,
        openBarriers: List<BarrierReport>
    ): String {
        val stageLabels = place.journeyStages.map { it.lastUpdatedLabel.lowercase() }
        val reviewLabels = reviews.map { it.timestamp.lowercase() }
        val allLabels = stageLabels + reviewLabels + openBarriers.map { it.timestampLabel.lowercase() }
        return when {
            allLabels.any { it.contains("today") || it.contains("just now") || it.contains("1 day") } ->
                "Confirmed today"
            allLabels.any { it.contains("day") || it.contains("week") || it.contains("synced") } ->
                "Recently updated"
            place.journeyStages.isNotEmpty() ->
                "Needs reconfirmation"
            else ->
                "Information unavailable"
        }
    }

    fun recommendSmartAlternatives(
        target: PlaceWithStats,
        candidates: List<PlaceWithStats>
    ): List<SmartAlternative> {
        return candidates
            .asSequence()
            .filter { it.place.id != target.place.id && it.place.cityId == target.place.cityId }
            .filter {
                it.canIVisit?.status == SuitabilityStatus.SUITABLE ||
                    it.canIVisit?.status == SuitabilityStatus.PARTIALLY_SUITABLE
            }
            .sortedWith(
                compareByDescending<PlaceWithStats> { it.canIVisit?.status == SuitabilityStatus.SUITABLE }
                    .thenByDescending { it.place.category.equals(target.place.category, ignoreCase = true) }
                    .thenByDescending { it.canIVisit?.matchPercentage ?: 0 }
                    .thenByDescending { it.overallScore }
            )
            .take(3)
            .map { alt ->
                val statusLabel = if (alt.canIVisit?.status == SuitabilityStatus.SUITABLE) {
                    "Meets all essential requirements"
                } else {
                    "Meets essential requirements"
                }
                val distKm = SupportedCities.haversineKm(
                    target.place.lat, target.place.lng,
                    alt.place.lat, alt.place.lng
                )
                val distText = SupportedCities.formatDistance(distKm)?.let { " • $it away" } ?: ""
                SmartAlternative(
                    placeStats = alt,
                    reason = "$statusLabel (${alt.place.category})$distText"
                )
            }
            .toList()
    }

    private fun assessRequirement(
        requirement: RequirementKey,
        isEssential: Boolean,
        place: Place,
        openBarriers: List<BarrierReport>
    ): RequirementAssessment {
        // Check if an open barrier report directly affects this requirement's stage
        val relatedStage = mapRequirementToStage(requirement)
        val blockingReport = openBarriers.firstOrNull { report ->
            report.stage == relatedStage && report.severity != BarrierSeverity.LOW
        }
        if (blockingReport != null) {
            return RequirementAssessment(
                requirement = requirement,
                isEssential = isEssential,
                availability = FeatureAvailability.TEMPORARILY_UNAVAILABLE,
                evidence = "Reported barrier: ${blockingReport.title} (${blockingReport.timestampLabel})"
            )
        }

        // Check explicit structured requirement map on Place
        val explicit = place.supportedRequirements[requirement]
        if (explicit != null) {
            val evidence = findEvidenceForRequirement(requirement, explicit, place)
            return RequirementAssessment(
                requirement = requirement,
                isEssential = isEssential,
                availability = explicit,
                evidence = evidence
            )
        }

        // Check corresponding journey stage if present
        val stageInfo = place.journeyStages.find { it.stage == relatedStage }
        if (stageInfo != null) {
            return RequirementAssessment(
                requirement = requirement,
                isEssential = isEssential,
                availability = stageInfo.availability,
                evidence = stageInfo.evidence
            )
        }

        return RequirementAssessment(
            requirement = requirement,
            isEssential = isEssential,
            availability = FeatureAvailability.UNKNOWN,
            evidence = "No verified venue evidence recorded yet"
        )
    }

    private fun findEvidenceForRequirement(
        requirement: RequirementKey,
        availability: FeatureAvailability,
        place: Place
    ): String {
        if (availability == FeatureAvailability.UNKNOWN) {
            return "No verified venue evidence recorded yet"
        }
        if (availability == FeatureAvailability.NOT_APPLICABLE) {
            return "Single-level layout or feature not applicable here"
        }

        val keywords = when (requirement) {
            RequirementKey.STEP_FREE_ENTRY -> listOf("step-free", "level", "ramp", "zero-step", "flat")
            RequirementKey.WIDE_DOORWAYS_90CM -> listOf("wide", "door", "automatic", "push plate", "clearance")
            RequirementKey.ACCESSIBLE_LIFT -> listOf("elevator", "lift", "annunciator")
            RequirementKey.ROLL_IN_WASHROOM -> listOf("restroom", "washroom", "changing places", "grab", "alarm")
            RequirementKey.FAMILY_CHANGING_SPACE -> listOf("family", "baby", "changing")
            RequirementKey.STROLLER_PARKING_WIDE_AISLES -> listOf("stroller", "aisle", "wide", "paved", "double")
            RequirementKey.HEARING_LOOP -> listOf("hearing", "loop", "audio", "headset", "assistive")
            RequirementKey.VISUAL_CAPTIONS_SIGNAGE -> listOf("caption", "visual", "signage", "numbering", "display")
            RequirementKey.TACTILE_PAVING_BRAILLE -> listOf("tactile", "braille", "high-contrast")
            RequirementKey.AUDIO_ANNOUNCEMENTS -> listOf("voice", "audible", "audio", "spoken")
            RequirementKey.QUIET_SENSORY_SPACE -> listOf("quiet", "sensory", "calm", "retreat")
            RequirementKey.LOW_GLARE_LIGHTING -> listOf("lighting", "glare", "reduced")
            RequirementKey.REST_SEATING_INTERVALS -> listOf("bench", "seating", "seat", "chair", "waiting")
            RequirementKey.ACCESSIBLE_PARKING_DROP_OFF -> listOf("parking", "drop-off", "curb", "shuttle")
        }

        val matchingAmenity = place.amenityDetails.firstOrNull { detail ->
            keywords.any { kw -> detail.contains(kw, ignoreCase = true) }
        }
        if (matchingAmenity != null) return matchingAmenity

        val stageInfo = place.journeyStages.find { it.stage == mapRequirementToStage(requirement) }
        if (stageInfo != null) return stageInfo.evidence

        return when (availability) {
            FeatureAvailability.AVAILABLE -> "Supported per venue accessibility profile"
            FeatureAvailability.UNAVAILABLE -> "Reported as unavailable at this venue"
            FeatureAvailability.TEMPORARILY_UNAVAILABLE -> "Temporarily unavailable"
            else -> "No verified venue evidence recorded yet"
        }
    }

    fun mapRequirementToStage(requirement: RequirementKey): JourneyStageType {
        return when (requirement) {
            RequirementKey.ACCESSIBLE_PARKING_DROP_OFF -> JourneyStageType.PARKING
            RequirementKey.STROLLER_PARKING_WIDE_AISLES -> JourneyStageType.APPROACH
            RequirementKey.STEP_FREE_ENTRY,
            RequirementKey.WIDE_DOORWAYS_90CM -> JourneyStageType.ENTRANCE
            RequirementKey.HEARING_LOOP,
            RequirementKey.VISUAL_CAPTIONS_SIGNAGE -> JourneyStageType.RECEPTION
            RequirementKey.ACCESSIBLE_LIFT,
            RequirementKey.TACTILE_PAVING_BRAILLE,
            RequirementKey.AUDIO_ANNOUNCEMENTS,
            RequirementKey.QUIET_SENSORY_SPACE,
            RequirementKey.LOW_GLARE_LIGHTING,
            RequirementKey.REST_SEATING_INTERVALS -> JourneyStageType.INTERNAL_MOVEMENT
            RequirementKey.ROLL_IN_WASHROOM,
            RequirementKey.FAMILY_CHANGING_SPACE -> JourneyStageType.WASHROOMS
        }
    }

    fun computeConfidence(
        place: Place,
        reviews: List<Review>,
        openBarriers: List<BarrierReport>
    ): Pair<ConfidenceLevel, String> {
        val knownStages = place.journeyStages.count { it.availability != FeatureAvailability.UNKNOWN }
        val verifiedReviews = reviews.count { it.verifiedVisit }
        val hasDisputed = openBarriers.any { it.status == BarrierReportStatus.DISPUTED }

        return when {
            knownStages >= 6 && verifiedReviews >= 2 && !hasDisputed ->
                ConfidenceLevel.HIGH to "$knownStages/7 journey stages documented • $verifiedReviews review entries"
            knownStages >= 4 || reviews.isNotEmpty() ->
                ConfidenceLevel.MODERATE to "$knownStages/7 journey stages documented${if (hasDisputed) " • conflicting reports exist" else ""}"
            else ->
                ConfidenceLevel.LOW to "Only $knownStages/7 stages documented; community verification needed"
        }
    }
}

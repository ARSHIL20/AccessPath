package com.example.model

enum class FeatureAvailability(val label: String) {
    AVAILABLE("Available"),
    UNAVAILABLE("Unavailable"),
    UNKNOWN("Unknown"),
    TEMPORARILY_UNAVAILABLE("Temporarily unavailable"),
    NOT_APPLICABLE("Not applicable")
}

enum class JourneyStageType(
    val id: String,
    val title: String,
    val stepOrder: Int
) {
    PARKING("parking", "Parking & Drop-off", 1),
    APPROACH("approach", "Approach & Pathways", 2),
    ENTRANCE("entrance", "Entrance & Doors", 3),
    RECEPTION("reception", "Reception & Counters", 4),
    INTERNAL_MOVEMENT("internal_movement", "Internal Movement", 5),
    WASHROOMS("washrooms", "Washrooms & Restrooms", 6),
    EXIT("exit", "Exit & Egress", 7);

    companion object {
        fun fromId(id: String): JourneyStageType? = entries.find { it.id == id }
    }
}

data class JourneyStageInfo(
    val stage: JourneyStageType,
    val availability: FeatureAvailability,
    val evidence: String,
    val photoRes: Int = 0,
    val lastUpdatedLabel: String,
    val knownBarriers: String? = null,
    val isSampleData: Boolean = true
)

enum class ConfidenceLevel(val label: String, val description: String) {
    HIGH("High Confidence", "Recent multi-stage evidence backed by community confirmations"),
    MODERATE("Moderate Confidence", "Partial stage evidence or older observations"),
    LOW("Low Confidence", "Limited evidence; verify key features before traveling")
}

enum class BarrierSeverity(val label: String) {
    CRITICAL("Critical Barrier"),
    MODERATE("Moderate Disruption"),
    LOW("Minor Advisory")
}

enum class BarrierReportStatus(val label: String) {
    ACTIVE("Active"),
    CONFIRMED("Confirmed"),
    RESOLVED("Resolved"),
    EXPIRED("Expired"),
    DISPUTED("Conflicting Reports"),
    MODERATED_HIDDEN("Removed by Moderation")
}

data class BarrierReport(
    val id: String,
    val placeId: String,
    val stage: JourneyStageType,
    val title: String,
    val description: String,
    val severity: BarrierSeverity,
    val status: BarrierReportStatus,
    val reportedAtMillis: Long,
    val expiresAtMillis: Long,
    val timestampLabel: String,
    val confirmationsCount: Int = 0,
    val disputesCount: Int = 0,
    val isSampleData: Boolean = false
) {
    val isCurrentlyOpen: Boolean
        get() = status == BarrierReportStatus.ACTIVE ||
                status == BarrierReportStatus.CONFIRMED ||
                status == BarrierReportStatus.DISPUTED

    fun isExpiredAt(nowMillis: Long): Boolean {
        return expiresAtMillis > 0L && nowMillis > expiresAtMillis && isCurrentlyOpen
    }
}

data class SensoryProfileDetails(
    val noiseLevel: String,
    val lightingCondition: String,
    val crowdingLevel: String,
    val quietSpaceAvailable: Boolean?,
    val sensoryNotes: String
)

data class VisitChecklistItem(
    val id: String,
    val label: String,
    val isChecked: Boolean = false
)

data class SavedVisitPlan(
    val placeId: String,
    val plannedDateLabel: String,
    val notes: String,
    val checklist: List<VisitChecklistItem>,
    val updatedAtMillis: Long
)

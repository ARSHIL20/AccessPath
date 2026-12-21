package com.example.model

enum class RequirementKey(
    val id: String,
    val label: String,
    val group: String,
    val description: String
) {
    STEP_FREE_ENTRY(
        id = "step_free_entry",
        label = "Step-free entrance",
        group = "Mobility & Wheelchair",
        description = "Zero steps or compliant ramp at primary public entry"
    ),
    WIDE_DOORWAYS_90CM(
        id = "wide_doorways_90cm",
        label = "Wide doorways (90cm+)",
        group = "Mobility & Wheelchair",
        description = "Sufficient clear width and automatic or low-effort doors"
    ),
    ACCESSIBLE_LIFT(
        id = "accessible_lift",
        label = "Spacious elevator / lift",
        group = "Mobility & Wheelchair",
        description = "Step-free multi-floor elevator with reachable controls"
    ),
    ROLL_IN_WASHROOM(
        id = "roll_in_washroom",
        label = "Roll-in accessible washroom",
        group = "Mobility & Wheelchair",
        description = "150cm turning circle, grab rails, and emergency cord"
    ),
    FAMILY_CHANGING_SPACE(
        id = "family_changing_space",
        label = "Family / baby changing area",
        group = "Stroller & Family",
        description = "Dedicated changing bench and stroller-friendly restroom"
    ),
    STROLLER_PARKING_WIDE_AISLES(
        id = "stroller_parking_wide_aisles",
        label = "Stroller aisles & parking",
        group = "Stroller & Family",
        description = "Wide aisles, gentle curb cuts, and buggy storage space"
    ),
    HEARING_LOOP(
        id = "hearing_loop",
        label = "Hearing loop / assistive listening",
        group = "Deaf & Hard of Hearing",
        description = "Induction loop at counters/halls or caption receivers"
    ),
    VISUAL_CAPTIONS_SIGNAGE(
        id = "visual_captions_signage",
        label = "Visual alerts & clear signage",
        group = "Deaf & Hard of Hearing",
        description = "Visual displays, open captions, and written counter guidance"
    ),
    TACTILE_PAVING_BRAILLE(
        id = "tactile_paving_braille",
        label = "Tactile paving & Braille",
        group = "Low Vision & Blind",
        description = "High-contrast tactile floor indicators and Braille plaques"
    ),
    AUDIO_ANNOUNCEMENTS(
        id = "audio_announcements",
        label = "Audible lift & directional cues",
        group = "Low Vision & Blind",
        description = "Voice floor annunciators and spoken transit/navigation cues"
    ),
    QUIET_SENSORY_SPACE(
        id = "quiet_sensory_space",
        label = "Quiet / low-sensory zone",
        group = "Sensory & Neurodivergent",
        description = "Designated calm retreat area away from heavy crowds"
    ),
    LOW_GLARE_LIGHTING(
        id = "low_glare_lighting",
        label = "Predictable low-glare lighting",
        group = "Sensory & Neurodivergent",
        description = "Non-flickering, gentle illumination and clear spatial flow"
    ),
    REST_SEATING_INTERVALS(
        id = "rest_seating_intervals",
        label = "Rest seating at intervals",
        group = "Seniors & Stamina",
        description = "Supportive benches with armrests along main routes"
    ),
    ACCESSIBLE_PARKING_DROP_OFF(
        id = "accessible_parking_drop_off",
        label = "Accessible parking / drop-off",
        group = "Arrival & Parking",
        description = "Step-free curbside drop-off or designated accessible bays"
    );

    companion object {
        fun fromId(id: String): RequirementKey? = entries.find { it.id == id }
    }
}

data class PassportProfile(
    val id: String,
    val name: String,
    val baseProfile: AccessibilityProfile,
    val essentialRequirements: Set<RequirementKey>,
    val preferredRequirements: Set<RequirementKey>
)

data class PrivacyPreferences(
    val minimizeLocationCollection: Boolean = true,
    val shareProfileInReviews: Boolean = true,
    val hidePersonalChecklistNotes: Boolean = true
)

data class AccessibilityPassport(
    val activeProfileId: String,
    val profiles: List<PassportProfile>,
    val privacy: PrivacyPreferences = PrivacyPreferences(),
    val familyModeEnabled: Boolean = false,
    val companionProfileIds: Set<String> = emptySet()
) {
    val activeProfile: PassportProfile
        get() = profiles.find { it.id == activeProfileId } ?: profiles.first()

    /**
     * When Family Mode is enabled, merges essential and preferred requirements across the active
     * profile and any selected companion profiles so multi-person outings check all needs.
     */
    fun effectiveProfile(): PassportProfile {
        val primary = activeProfile
        if (!familyModeEnabled || companionProfileIds.isEmpty()) return primary
        val selected = listOf(primary) + profiles.filter {
            companionProfileIds.contains(it.id) && it.id != primary.id
        }
        val combinedEssentials = selected.flatMap { it.essentialRequirements }.toSet()
        val combinedPreferred = selected.flatMap { it.preferredRequirements }.toSet() - combinedEssentials
        val label = if (selected.size > 1) {
            "Family Mode (${selected.size} profiles)"
        } else {
            primary.name
        }
        return primary.copy(
            name = label,
            essentialRequirements = combinedEssentials,
            preferredRequirements = combinedPreferred
        )
    }
}

object DefaultPassports {
    val initialPassport = AccessibilityPassport(
        activeProfileId = "passport_wheelchair",
        profiles = listOf(
            PassportProfile(
                id = "passport_wheelchair",
                name = "Wheelchair Access",
                baseProfile = AccessibilityProfile.WHEELCHAIR,
                essentialRequirements = setOf(
                    RequirementKey.STEP_FREE_ENTRY,
                    RequirementKey.WIDE_DOORWAYS_90CM,
                    RequirementKey.ROLL_IN_WASHROOM
                ),
                preferredRequirements = setOf(
                    RequirementKey.ACCESSIBLE_LIFT,
                    RequirementKey.ACCESSIBLE_PARKING_DROP_OFF
                )
            ),
            PassportProfile(
                id = "passport_deaf",
                name = "Deaf / Hard of Hearing",
                baseProfile = AccessibilityProfile.DEAF_HARD_OF_HEARING,
                essentialRequirements = setOf(
                    RequirementKey.VISUAL_CAPTIONS_SIGNAGE
                ),
                preferredRequirements = setOf(
                    RequirementKey.HEARING_LOOP,
                    RequirementKey.QUIET_SENSORY_SPACE
                )
            ),
            PassportProfile(
                id = "passport_walker",
                name = "Senior / Walker / Cane",
                baseProfile = AccessibilityProfile.WALKER_CANE,
                essentialRequirements = setOf(
                    RequirementKey.STEP_FREE_ENTRY,
                    RequirementKey.REST_SEATING_INTERVALS
                ),
                preferredRequirements = setOf(
                    RequirementKey.ACCESSIBLE_LIFT,
                    RequirementKey.ACCESSIBLE_PARKING_DROP_OFF
                )
            ),
            PassportProfile(
                id = "passport_vision",
                name = "Low Vision / Blind",
                baseProfile = AccessibilityProfile.LOW_VISION,
                essentialRequirements = setOf(
                    RequirementKey.TACTILE_PAVING_BRAILLE
                ),
                preferredRequirements = setOf(
                    RequirementKey.AUDIO_ANNOUNCEMENTS,
                    RequirementKey.LOW_GLARE_LIGHTING
                )
            ),
            PassportProfile(
                id = "passport_sensory",
                name = "Sensory / Neurodivergent",
                baseProfile = AccessibilityProfile.SENSORY,
                essentialRequirements = setOf(
                    RequirementKey.QUIET_SENSORY_SPACE
                ),
                preferredRequirements = setOf(
                    RequirementKey.LOW_GLARE_LIGHTING,
                    RequirementKey.VISUAL_CAPTIONS_SIGNAGE
                )
            ),
            PassportProfile(
                id = "passport_stroller",
                name = "Parent with Stroller",
                baseProfile = AccessibilityProfile.STROLLER,
                essentialRequirements = setOf(
                    RequirementKey.STEP_FREE_ENTRY,
                    RequirementKey.STROLLER_PARKING_WIDE_AISLES
                ),
                preferredRequirements = setOf(
                    RequirementKey.FAMILY_CHANGING_SPACE,
                    RequirementKey.ACCESSIBLE_LIFT
                )
            )
        )
    )
}

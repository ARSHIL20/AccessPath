package com.example.data

import com.example.R
import com.example.model.AccessibilityCategory
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageInfo
import com.example.model.JourneyStageType
import com.example.model.Place
import com.example.model.RequirementKey
import com.example.model.Review
import com.example.model.SensoryProfileDetails

object SamplePlacesData {

    private fun buildJourney(
        img: Int,
        parking: Pair<FeatureAvailability, String>,
        approach: Pair<FeatureAvailability, String>,
        entrance: Pair<FeatureAvailability, String>,
        reception: Pair<FeatureAvailability, String>,
        internal: Pair<FeatureAvailability, String>,
        washrooms: Pair<FeatureAvailability, String>,
        exit: Pair<FeatureAvailability, String>,
        updated: String = "Sample data • Verified Nov 2025",
        entranceBarrier: String? = null,
        internalBarrier: String? = null
    ): List<JourneyStageInfo> = listOf(
        JourneyStageInfo(
            stage = JourneyStageType.PARKING,
            availability = parking.first,
            evidence = parking.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.APPROACH,
            availability = approach.first,
            evidence = approach.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.ENTRANCE,
            availability = entrance.first,
            evidence = entrance.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            knownBarriers = entranceBarrier,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.RECEPTION,
            availability = reception.first,
            evidence = reception.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.INTERNAL_MOVEMENT,
            availability = internal.first,
            evidence = internal.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            knownBarriers = internalBarrier,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.WASHROOMS,
            availability = washrooms.first,
            evidence = washrooms.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            isSampleData = true
        ),
        JourneyStageInfo(
            stage = JourneyStageType.EXIT,
            availability = exit.first,
            evidence = exit.second,
            photoRes = img,
            lastUpdatedLabel = updated,
            isSampleData = true
        )
    )

    val initialPlaces: List<Place> = listOf(
        Place(
            id = "place_1",
            name = "Grand Central Transit Concourse",
            category = "Transit Hub",
            address = "450 Concourse Way",
            neighborhood = "Downtown Core",
            description = "Major rail and metro terminus featuring level boarding platforms, audible train announcements, and tactile wayfinding strips throughout.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Zero-step level boarding from platform to carriages",
                "Four dual-capacity glass elevators connecting mezzanine and platforms",
                "Universal accessible restroom with emergency pull-cord alarm",
                "Dedicated wheelchair waiting bays with AC and USB power",
                "Continuous high-contrast yellow tactile guidance paving"
            ),
            openingHours = "24 Hours Daily",
            imageDrawableRes = R.drawable.img_transit_hub_1791713415968,
            mapX = 0.48f,
            mapY = 0.45f,
            lat = 37.7892,
            lng = -122.4014,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "High during commuter peaks (75-82 dB)",
                lightingCondition = "Bright uniform concourse LED lighting",
                crowdingLevel = "Busy during rush hours, moderate midday",
                quietSpaceAvailable = false,
                sensoryNotes = "No dedicated quiet room; east concourse mezzanine alcove is calmer outside 8-9 AM."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_transit_hub_1791713415968,
                parking = FeatureAvailability.AVAILABLE to "Flush curb cut drop-off bay directly outside North Concourse.",
                approach = FeatureAvailability.AVAILABLE to "Wide tactile-paved plaza with 1:24 grade curb ramps.",
                entrance = FeatureAvailability.AVAILABLE to "Automated double sliding doors (140cm width) with zero threshold.",
                reception = FeatureAvailability.AVAILABLE to "Lowered ticket counter with induction hearing loop.",
                internal = FeatureAvailability.AVAILABLE to "4 dual-capacity glass lifts + tactile guidance strips to all platforms.",
                washrooms = FeatureAvailability.AVAILABLE to "Spacious universal washroom on Mezzanine West with grab rails and pull cord.",
                exit = FeatureAvailability.AVAILABLE to "Step-free emergency egress and wide accessible fare gates."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_2",
            name = "Civic Centre Modern Art Museum",
            category = "Art Museum",
            address = "120 Cultural Plaza",
            neighborhood = "Arts District",
            description = "Contemporary art museum designed with wide continuous galleries, step-free access, gentle ramps, and touchable tactile art models.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Gradual 1:20 incline ramp at main foyer with automatic push plates",
                "High-contrast gallery room numbering with Braille plaques",
                "Two spacious elevators with voice annunciators on all floors",
                "Sensory-friendly morning hours with reduced lighting and low sound",
                "Roll-under interactive touch screens at accessible 75cm height"
            ),
            openingHours = "10:00 AM – 6:00 PM (Tue–Sun)",
            imageDrawableRes = R.drawable.img_art_museum_1791713436963,
            mapX = 0.35f,
            mapY = 0.38f,
            lat = 37.7794,
            lng = -122.4182,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Low / Calm acoustic galleries",
                lightingCondition = "Controlled low-glare gallery spotlights",
                crowdingLevel = "Low to moderate on weekdays",
                quietSpaceAvailable = true,
                sensoryNotes = "Quiet reflection alcove on Level 2 plus Sensory Morning hours Sundays 9-10 AM."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_art_museum_1791713436963,
                parking = FeatureAvailability.AVAILABLE to "4 accessible bays in underground garage directly beside lobby lift.",
                approach = FeatureAvailability.AVAILABLE to "Level stone plaza leading to 1:20 entrance ramp.",
                entrance = FeatureAvailability.AVAILABLE to "Push-plate automatic glass entrance doors (115cm clear).",
                reception = FeatureAvailability.AVAILABLE to "Lowered check-in desk with tactile map and hearing loop.",
                internal = FeatureAvailability.AVAILABLE to "2 voice-announced elevators and wide 2.4m gallery corridors.",
                washrooms = FeatureAvailability.AVAILABLE to "Roll-in accessible stalls with emergency alarm on every level.",
                exit = FeatureAvailability.AVAILABLE to "Level sculpture courtyard exit matching main entry path."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.UNAVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_3",
            name = "Harborview Waterfront Gardens",
            category = "City Park",
            address = "88 Marina Shoreline",
            neighborhood = "Harbor District",
            description = "Sprawling public park with smooth asphalt waterfront paths, sensory herb garden, and accessible wooden viewing boardwalks.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS
            ),
            amenityDetails = listOf(
                "3.5 km completely flat, smoothly paved coastal pathway",
                "Ergonomic rest benches with backrests and armrests every 60 meters",
                "Accessible family restroom near the marina visitors kiosk",
                "Accessible picnic tables with 1.2m wheelchair overhang clearances"
            ),
            openingHours = "6:00 AM – 10:00 PM Daily",
            imageDrawableRes = R.drawable.img_waterfront_park_1791713462668,
            mapX = 0.72f,
            mapY = 0.28f,
            lat = 37.8052,
            lng = -122.4087,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Gentle ambient water & breeze; busier near pier",
                lightingCondition = "Natural daylight; shaded pergolas along west promenade",
                crowdingLevel = "Open layout with low crowding along south lawn",
                quietSpaceAvailable = true,
                sensoryNotes = "Sensory herb garden offers calm sheltered seating away from foot traffic."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_waterfront_park_1791713462668,
                parking = FeatureAvailability.AVAILABLE to "6 wide accessible bays adjacent to Marina Visitor Kiosk.",
                approach = FeatureAvailability.AVAILABLE to "3.5 km continuous zero-step paved coastal trail.",
                entrance = FeatureAvailability.AVAILABLE to "Open barrier-free park promenade (no gates or turnstiles).",
                reception = FeatureAvailability.AVAILABLE to "Outdoor accessible information kiosk with high-contrast park map.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level outdoor park; boardwalks have 1:25 flush joints.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible family restroom with baby changing station near kiosk.",
                exit = FeatureAvailability.AVAILABLE to "Multiple level exits connecting directly to Harbor Boulevard."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNAVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNKNOWN,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_4",
            name = "Central Metropolitan Public Library",
            category = "Public Library",
            address = "310 Knowledge Avenue",
            neighborhood = "Midtown",
            description = "Multi-level public library with assistive workstations, hearing loop service desks, and an adult changing facilities suite.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Double sliding motion sensor entrance with wide 110cm clearance",
                "Changing Places accredited restroom with ceiling track hoist and adult bench",
                "Hearing induction loop at all info counters and lecture hall",
                "Motorized height-adjustable computer workstations on Level 2",
                "Large-print catalog search terminals and screen reader headsets"
            ),
            openingHours = "9:00 AM – 8:00 PM (Mon–Sat)",
            imageDrawableRes = R.drawable.img_public_library_1791713499087,
            mapX = 0.52f,
            mapY = 0.32f,
            lat = 37.7812,
            lng = -122.4162,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Very quiet across study levels (<45 dB)",
                lightingCondition = "Diffused glare-free architectural skylights & task lamps",
                crowdingLevel = "Low crowding on Levels 2–3",
                quietSpaceAvailable = true,
                sensoryNotes = "Dedicated glass-enclosed silent reading rooms and sensory study booths."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_public_library_1791713499087,
                parking = FeatureAvailability.AVAILABLE to "Step-free curbside drop-off + 5 accessible bays on Knowledge Ave.",
                approach = FeatureAvailability.AVAILABLE to "Wide tactile sidewalk leading straight to main glass atrium.",
                entrance = FeatureAvailability.AVAILABLE to "110cm dual motion-sensor sliding doors with flush floor.",
                reception = FeatureAvailability.AVAILABLE to "Dual-height reference desk with active induction hearing loop.",
                internal = FeatureAvailability.AVAILABLE to "Wide book aisles (135cm+) and high-capacity Braille/voice lifts.",
                washrooms = FeatureAvailability.AVAILABLE to "Changing Places suite with ceiling hoist & adult bench on Ground Floor.",
                exit = FeatureAvailability.AVAILABLE to "Automated sliding exits on both Knowledge Ave and Garden side."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_5",
            name = "Old Merchant Historic Arcade",
            category = "Historic Market",
            address = "14 Heritage Lane",
            neighborhood = "Old Quarter",
            description = "Historic Victorian market hall. The East portal features a modern ramp, though the West entrance still has preserved stone steps.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING
            ),
            amenityDetails = listOf(
                "Step-free entrance strictly via East Gate with automated ramp",
                "Interior brick pavers are mostly flat, with minor historic joints",
                "Single wheelchair accessible WC located on the south mezzanine via staff lift",
                "Resting booths in the central courtyard food court"
            ),
            openingHours = "8:30 AM – 7:00 PM Daily",
            imageDrawableRes = R.drawable.img_historic_arcade_1791716947902,
            mapX = 0.28f,
            mapY = 0.55f,
            lat = 37.7698,
            lng = -122.4285,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Echoing Victorian arcade acoustics (moderate-high)",
                lightingCondition = "Mixed natural clerestory skylight and warm shop lanterns",
                crowdingLevel = "Busy weekend market aisles",
                quietSpaceAvailable = false,
                sensoryNotes = "Historic vaulted ceiling amplifies crowd chatter; quieter before 10:30 AM."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_historic_arcade_1791716947902,
                parking = FeatureAvailability.UNKNOWN to "Street metered bays nearby; no dedicated venue accessible bay verified.",
                approach = FeatureAvailability.AVAILABLE to "Cobblestone lane smoothed with continuous granite wheel strips along East Gate.",
                entrance = FeatureAvailability.AVAILABLE to "Step-free access ONLY via East Gate ramp; West Gate has 3 stone steps.",
                reception = FeatureAvailability.UNAVAILABLE to "No central reception counter or induction hearing loop installed.",
                internal = FeatureAvailability.AVAILABLE to "Ground arcade is level; South mezzanine requires staff-operated platform lift.",
                washrooms = FeatureAvailability.UNAVAILABLE to "Single compact accessible WC requires staff escort; lacks full 150cm roll-in circle.",
                exit = FeatureAvailability.AVAILABLE to "Exit via East Gate ramp; avoid West Gate stair exit."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.UNAVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.UNAVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNAVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.UNAVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.UNKNOWN
            )
        ),
        Place(
            id = "place_6",
            name = "St. Luke Regional Diagnostic Pavilion",
            category = "Healthcare",
            address = "500 Wellness Boulevard",
            neighborhood = "Medical Campus",
            description = "State-of-the-art public healthcare pavilion featuring full universal accessibility, low counters, and wide corridors.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Automatic revolving door with slow-speed wheelchair button and side automatic swing doors",
                "High-speed hospital-grade bed & chair elevators with priority call buttons",
                "Wheelchair-height check-in counters and low self-service kiosks",
                "Color-coded tactile wayfinding floor lines leading to all clinical suites",
                "Restrooms with power-assisted sliding doors and grab bars"
            ),
            openingHours = "24 Hours Daily",
            imageDrawableRes = R.drawable.img_hospital_pavilion_1791716977552,
            mapX = 0.65f,
            mapY = 0.62f,
            lat = 37.7634,
            lng = -122.3995,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Quiet calm clinical waiting lounges",
                lightingCondition = "Non-flickering indirect corridor illumination",
                crowdingLevel = "Controlled appointments; spacious lounges",
                quietSpaceAvailable = true,
                sensoryNotes = "Private low-stimulation waiting suites available at Patient Services desk."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_hospital_pavilion_1791716977552,
                parking = FeatureAvailability.AVAILABLE to "Covered zero-step patient drop-off & 20 accessible garage bays.",
                approach = FeatureAvailability.AVAILABLE to "Heated non-slip canopy walkway with tactile guidance strips.",
                entrance = FeatureAvailability.AVAILABLE to "Dual automatic swing doors beside slow-speed accessible portal.",
                reception = FeatureAvailability.AVAILABLE to "Low 74cm counters with hearing loops and visual queue displays.",
                internal = FeatureAvailability.AVAILABLE to "Hospital-grade spacious elevators and 3m wide corridors.",
                washrooms = FeatureAvailability.AVAILABLE to "Power-assisted sliding doors and dual-side grab bar suites.",
                exit = FeatureAvailability.AVAILABLE to "Direct flush exit to covered ambulance and paratransit bay."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_7",
            name = "Horizon Community Symphony Hall",
            category = "Cultural Center",
            address = "75 Symphony Walk",
            neighborhood = "Arts District",
            description = "Modern acoustic performance venue with integrated companion wheelchair spaces, assisted audio headsets, and step-free foyer.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Seamless street-to-seat wheelchair access across orchestra level",
                "Infrared assisted listening headsets and neck loops available gratis",
                "Spacious passenger elevator serving dress circle and balconies",
                "Two accessible stalls per floor with right and left-hand grab bar configurations"
            ),
            openingHours = "11:00 AM – 10:00 PM (Show Days)",
            imageDrawableRes = R.drawable.img_symphony_hall_1791717005320,
            mapX = 0.40f,
            mapY = 0.42f,
            lat = 37.7781,
            lng = -122.4208,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Quiet foyer outside intermission; live concert audio inside",
                lightingCondition = "Warm architectural dimming; illuminated step edges",
                crowdingLevel = "Moderate pre-show; calm during performances",
                quietSpaceAvailable = true,
                sensoryNotes = "Sound-isolated quiet lounge adjacent to North Lobby box office."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_symphony_hall_1791717005320,
                parking = FeatureAvailability.AVAILABLE to "Valet and curbside drop-off directly on Symphony Walk.",
                approach = FeatureAvailability.AVAILABLE to "Wide level granite forecourt.",
                entrance = FeatureAvailability.AVAILABLE to "Step-free foyer doors with dedicated accessible lane.",
                reception = FeatureAvailability.AVAILABLE to "Box office with T-coil hearing loop & infrared neck loops.",
                internal = FeatureAvailability.AVAILABLE to "Smooth passenger elevator to balconies; level orchestra aisles.",
                washrooms = FeatureAvailability.AVAILABLE to "Left and right transfer accessible stalls on every floor.",
                exit = FeatureAvailability.AVAILABLE to "Level lobby egress with ushers assisting accessible rows."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_8",
            name = "Pinecrest Community Sports Complex",
            category = "Civic Recreation",
            address = "220 Recreation Parkway",
            neighborhood = "North District",
            description = "Public community sports facility with ramped pool access, accessible court viewing stands, and adaptive gym equipment.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING
            ),
            amenityDetails = listOf(
                "Aquatics center equipped with hydraulic pool chair hoist and gradual ramp",
                "Accessible locker rooms with barrier-free roll-in showers and folding benches",
                "Ramped viewing gallery overlooking indoor basketball courts",
                "Automatic push-button doors at all main wing intersections"
            ),
            openingHours = "6:00 AM – 9:30 PM (Mon–Sun)",
            imageDrawableRes = R.drawable.img_sports_complex_1791717038248,
            mapX = 0.55f,
            mapY = 0.18f,
            lat = 37.8011,
            lng = -122.4298,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "High in pool & basketball courts; moderate in lobby",
                lightingCondition = "Bright overhead court LEDs",
                crowdingLevel = "Moderate weekdays, busy Saturday mornings",
                quietSpaceAvailable = false,
                sensoryNotes = "No dedicated quiet zone; fitness studio upper corridor is quieter."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_sports_complex_1791717038248,
                parking = FeatureAvailability.AVAILABLE to "10 accessible parking stalls beside front entry ramp.",
                approach = FeatureAvailability.AVAILABLE to "Flat concrete walkway with wide curb cut.",
                entrance = FeatureAvailability.AVAILABLE to "Push-button automatic double doors at reception atrium.",
                reception = FeatureAvailability.AVAILABLE to "Lowered membership desk; visual scoreboard cues in gym.",
                internal = FeatureAvailability.AVAILABLE to "Elevator to upper track + hydraulic pool hoist & zero-depth ramp.",
                washrooms = FeatureAvailability.AVAILABLE to "Roll-in accessible locker rooms with transfer benches.",
                exit = FeatureAvailability.AVAILABLE to "Flush emergency and courtyard exits."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.UNAVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.UNAVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_9",
            name = "Pacific Maritime Ferry Terminal",
            category = "Ferry Port",
            address = "1 Ferry Building Pier",
            neighborhood = "Harbor District",
            description = "Major coastal commuter terminal offering floating hydraulic ramps that self-level with tides for zero-step boarding onto ferries.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Tide-compensating hydraulic gangways for level vessel boarding",
                "Audible maritime departure bells and visual bilingual LED sign boards",
                "Priority boarding line and assisted embarkation crew",
                "Wide automatic sliding doors connecting concourse to docks"
            ),
            openingHours = "5:30 AM – 11:30 PM Daily",
            imageDrawableRes = R.drawable.img_ferry_pier_1791719313054,
            mapX = 0.82f,
            mapY = 0.36f,
            lat = 37.7955,
            lng = -122.3937,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Moderate terminal chatter & intermittent departure bells",
                lightingCondition = "Bright waterfront daylight through glass concourse",
                crowdingLevel = "Peaks 10 minutes before ferry departures",
                quietSpaceAvailable = false,
                sensoryNotes = "Covered outdoor pier apron is calmer between departures."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_ferry_pier_1791719313054,
                parking = FeatureAvailability.AVAILABLE to "Curbside paratransit & drop-off zone in front of Pier Plaza.",
                approach = FeatureAvailability.AVAILABLE to "Wide flat waterfront promenade.",
                entrance = FeatureAvailability.AVAILABLE to "Automated sliding gates linking plaza to boarding concourse.",
                reception = FeatureAvailability.AVAILABLE to "Bilingual LED departure screens + visual boarding indicators.",
                internal = FeatureAvailability.AVAILABLE to "Hydraulic tide-leveling gangways directly onto main ferry cabins.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible restrooms inside terminal concourse and ferry main deck.",
                exit = FeatureAvailability.AVAILABLE to "Step-free disembarkation via priority dock lane."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_10",
            name = "Heritage Botanical Conservatory",
            category = "Botanical Garden",
            address = "600 Golden Pavilion",
            neighborhood = "West Park",
            description = "Victorian glass palm conservatory featuring level composite boardwalk paths, scented touch gardens, and electric mobility scooter rentals.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING
            ),
            amenityDetails = listOf(
                "Free motorized mobility scooter and wheelchair loan at reception",
                "Smooth wide composite decking through tropical and arid biomes",
                "Raised sensory plant displays with Braille and high-contrast labels",
                "Bench alcoves nestled every 35 meters in peaceful greenhouse wings"
            ),
            openingHours = "9:30 AM – 5:00 PM Daily",
            imageDrawableRes = R.drawable.img_botanical_garden_1791719288905,
            mapX = 0.18f,
            mapY = 0.32f,
            lat = 37.7726,
            lng = -122.4612,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Very calm natural greenhouse ambiance",
                lightingCondition = "Soft diffused glasshouse daylight",
                crowdingLevel = "Peaceful weekdays; gentle flow weekends",
                quietSpaceAvailable = true,
                sensoryNotes = "East Orchid Pavilion alcove provides calm shaded rest seating."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_botanical_garden_1791719288905,
                parking = FeatureAvailability.AVAILABLE to "5 accessible spaces right beside West Conservatory gate.",
                approach = FeatureAvailability.AVAILABLE to "Smooth compacted stone & composite garden approach.",
                entrance = FeatureAvailability.AVAILABLE to "Wide power-assisted entry doors with flush threshold.",
                reception = FeatureAvailability.AVAILABLE to "Free mobility scooter loan desk & Braille plant guidebooks.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level boardwalk loop throughout all glass domes.",
                washrooms = FeatureAvailability.AVAILABLE to "Step-free accessible washroom adjacent to Visitor Pavilion.",
                exit = FeatureAvailability.AVAILABLE to "Level exit ramp returning directly to Garden Promenade."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_11",
            name = "City Municipal Hall & Civic Chambers",
            category = "Civic Center",
            address = "1 Dr. Carlton Goodlett Plaza",
            neighborhood = "Downtown Core",
            description = "Historic municipal complex with modern ADA retrofits including west ramp entrance, automatic brass double doors, and captioning in council chambers.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Accessible security portal and low metal-detector threshold",
                "Elevators serving all 4 floors with voice prompts and tactile buttons",
                "Real-time CART live transcription screens in public hearing rooms",
                "Companion wheelchair spaces alongside elected chambers floor"
            ),
            openingHours = "8:00 AM – 5:00 PM (Mon–Fri)",
            imageDrawableRes = R.drawable.img_historic_arcade_1791716947902,
            mapX = 0.45f,
            mapY = 0.52f,
            lat = 37.7792,
            lng = -122.4191,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Quiet marble rotunda except during civic hearings",
                lightingCondition = "Even dome daylight + warm wall sconces",
                crowdingLevel = "Low to moderate",
                quietSpaceAvailable = true,
                sensoryNotes = "Small quiet waiting room adjacent to Clerk Suite 110."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_historic_arcade_1791716947902,
                parking = FeatureAvailability.AVAILABLE to "Underground Civic Garage with elevator access to West Lobby.",
                approach = FeatureAvailability.AVAILABLE to "Granite ramp on West Plaza avoiding main ceremonial stairs.",
                entrance = FeatureAvailability.AVAILABLE to "Automatic brass double doors + wide accessible security lane.",
                reception = FeatureAvailability.AVAILABLE to "CART captioning screens & hearing loop in chambers.",
                internal = FeatureAvailability.TEMPORARILY_UNAVAILABLE to "West Wing passenger elevator under maintenance; East Wing lift active.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible restrooms on Ground Floor and Level 2.",
                exit = FeatureAvailability.AVAILABLE to "Level exit via West Plaza ramp.",
                internalBarrier = "West Wing lift scheduled repair (sample alert)"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_12",
            name = "Beacon Hill Science & Planetarium Discovery Center",
            category = "Science Center",
            address = "700 Observatory Way",
            neighborhood = "North Hill",
            description = "Interactive technology and space museum featuring sensory breakout rooms, roll-in planetarium wheelchair spaces, and tactile astro-models.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Sensory quiet room equipped with noise-cancelling headphones and weighted blankets",
                "Planetarium dome equipped with 6 designated companion wheelchair recliners",
                "Audio-described exhibit tours and tactile 3D celestial models",
                "Large push-plate automatic entrances between exhibit wings"
            ),
            openingHours = "10:00 AM – 7:00 PM (Daily)",
            imageDrawableRes = R.drawable.img_public_library_1791713499087,
            mapX = 0.32f,
            mapY = 0.22f,
            lat = 37.8005,
            lng = -122.4385,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Lively interactive halls; dedicated quiet room available",
                lightingCondition = "Low-glare planetarium corridors with illuminated floor guides",
                crowdingLevel = "Moderate weekdays; busy school field trips 10 AM–1 PM",
                quietSpaceAvailable = true,
                sensoryNotes = "Sensory breakout suite near Planetarium entrance includes headphones & dim lighting."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_public_library_1791713499087,
                parking = FeatureAvailability.AVAILABLE to "Dedicated shuttle drop-off & 8 accessible bays at Observatory Gate.",
                approach = FeatureAvailability.AVAILABLE to "Gentle 1:22 terrace ramp from parking to plaza.",
                entrance = FeatureAvailability.AVAILABLE to "Wide push-plate doors into sunlit lobby.",
                reception = FeatureAvailability.AVAILABLE to "Sensory kits, audio guides, and caption tablets at Guest Desk.",
                internal = FeatureAvailability.AVAILABLE to "2 large elevators + roll-in planetarium viewing terrace.",
                washrooms = FeatureAvailability.AVAILABLE to "Family and adult accessible restrooms on Ground and Mezzanine.",
                exit = FeatureAvailability.AVAILABLE to "Step-free lobby exit."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_13",
            name = "University Central Student Forum & Hub",
            category = "Higher Ed",
            address = "240 Campus Walk",
            neighborhood = "University Campus",
            description = "Multi-level student commons featuring gentle switchback ramps, ergonomic low-height group study pods, and accessible dining hall counters.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING
            ),
            amenityDetails = listOf(
                "Dual oversized freight/passenger elevator serving all 3 forum floors",
                "Lowered micro-kitchen food serving counters and beverage dispensers",
                "Height-adjustable study desks with integrated power outlets",
                "Gender-neutral universal accessible restrooms with push-button lock"
            ),
            openingHours = "7:00 AM – 11:00 PM (Daily)",
            imageDrawableRes = R.drawable.img_hospital_pavilion_1791716977552,
            mapX = 0.22f,
            mapY = 0.68f,
            lat = 37.7582,
            lng = -122.4412,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Bustling dining level; quieter study pods on Level 3",
                lightingCondition = "Bright daylight windows",
                crowdingLevel = "High between classes (12-2 PM)",
                quietSpaceAvailable = null,
                sensoryNotes = "Acoustic study booths exist on Level 3, though dedicated sensory room status is unconfirmed."
            ),
            // Intentionally incomplete documentation on Place 13 to authentically demonstrate
            // "Insufficient Information" & Low/Moderate Confidence when key data is unverified
            journeyStages = listOf(
                JourneyStageInfo(
                    stage = JourneyStageType.PARKING,
                    availability = FeatureAvailability.UNKNOWN,
                    evidence = "Campus visitor permit parking location not yet verified in sample audit.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Pending verification"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.APPROACH,
                    availability = FeatureAvailability.AVAILABLE,
                    evidence = "Gentle switchback campus ramp leading from Campus Walk.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Sample data • Verified Nov 2025"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.ENTRANCE,
                    availability = FeatureAvailability.AVAILABLE,
                    evidence = "Wide glass entry doors with accessible push-button opener.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Sample data • Verified Nov 2025"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.RECEPTION,
                    availability = FeatureAvailability.UNKNOWN,
                    evidence = "Help desk hearing loop and visual captioning status not recorded.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Pending verification"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.INTERNAL_MOVEMENT,
                    availability = FeatureAvailability.AVAILABLE,
                    evidence = "Oversized elevator serves all 3 forum levels.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Sample data • Verified Nov 2025"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.WASHROOMS,
                    availability = FeatureAvailability.UNKNOWN,
                    evidence = "Turning radius & hoist availability in Level 2 washroom unverified.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Pending verification"
                ),
                JourneyStageInfo(
                    stage = JourneyStageType.EXIT,
                    availability = FeatureAvailability.AVAILABLE,
                    evidence = "Level patio exit to South Quad.",
                    photoRes = R.drawable.img_hospital_pavilion_1791716977552,
                    lastUpdatedLabel = "Sample data • Verified Nov 2025"
                )
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.UNKNOWN,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNKNOWN,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.UNKNOWN,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNKNOWN,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.UNKNOWN,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNKNOWN,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.UNKNOWN
            )
        ),
        Place(
            id = "place_14",
            name = "Lumière Art-House Community Cinema",
            category = "Cultural Cinema",
            address = "42 Cinema Alley",
            neighborhood = "Old Quarter",
            description = "Renovated indie theater featuring open caption screenings, street-level foyer, companion seating in prime viewing rows, and cup-holder audio receivers.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Closed caption personal display units and assisted audio headsets at box office",
                "Zero-stair access from ticket booth directly into all 3 screening auditoriums",
                "Wide armrest luxury seats with liftable sidebars for easy slide transfers",
                "All-gender accessible washroom with emergency pull alarm on ground floor"
            ),
            openingHours = "1:00 PM – 11:00 PM (Wed–Sun)",
            imageDrawableRes = R.drawable.img_symphony_hall_1791717005320,
            mapX = 0.38f,
            mapY = 0.60f,
            lat = 37.7675,
            lng = -122.4215,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Quiet foyer; sensory-friendly matinees Sundays at 1 PM",
                lightingCondition = "Dim auditoriums with continuous glowing aisle step lights",
                crowdingLevel = "Calm matinees; moderate Friday/Saturday evenings",
                quietSpaceAvailable = true,
                sensoryNotes = "Small lobby alcove available for stepping out during screenings."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_symphony_hall_1791717005320,
                parking = FeatureAvailability.AVAILABLE to "Drop-off zone directly at Cinema Alley curb ramp.",
                approach = FeatureAvailability.AVAILABLE to "Flat resurfaced pedestrian alley.",
                entrance = FeatureAvailability.AVAILABLE to "Flush ground-floor foyer doors.",
                reception = FeatureAvailability.AVAILABLE to "Open-caption schedules, caption cups, and neck loops at counter.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level ground floor connecting directly to all 3 screens.",
                washrooms = FeatureAvailability.AVAILABLE to "All-gender accessible washroom with emergency pull cord.",
                exit = FeatureAvailability.AVAILABLE to "Level foyer exit."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        ),
        Place(
            id = "place_15",
            name = "Riverfront Public Market & Food Pavilion",
            category = "Food Market",
            address = "90 River Walk",
            neighborhood = "Riverside",
            description = "Covered artisanal market with wide polished concrete concourses, roll-up dining counters, and level access to outdoor river terraces.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Polished non-slip concrete flooring without steps or thresholds throughout",
                "Dedicated low dining counter sections with knee clearance at every eatery",
                "Accessible restroom bank with wide baby changing and automatic faucets",
                "Spacious outdoor riverside terrace with gentle 1:24 grade connecting ramp"
            ),
            openingHours = "8:00 AM – 9:00 PM (Daily)",
            imageDrawableRes = R.drawable.img_historic_arcade_1791716947902,
            mapX = 0.62f,
            mapY = 0.48f,
            lat = 37.7788,
            lng = -122.3912,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "High food-hall dining hubbub at lunchtime",
                lightingCondition = "Bright overhead industrial trusses + riverside daylight",
                crowdingLevel = "Busy 12–2 PM and weekends",
                quietSpaceAvailable = false,
                sensoryNotes = "Outdoor riverside terrace offers calmer acoustics than main food hall."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_historic_arcade_1791716947902,
                parking = FeatureAvailability.AVAILABLE to "Surface lot with 6 accessible bays right outside North Market door.",
                approach = FeatureAvailability.AVAILABLE to "Wide level River Walk promenade.",
                entrance = FeatureAvailability.AVAILABLE to "Wide open market barn doors with level concrete threshold.",
                reception = FeatureAvailability.AVAILABLE to "Clear overhead food-stall signage and lowered ordering counters.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level market concourse plus 1:24 riverside terrace ramp.",
                washrooms = FeatureAvailability.AVAILABLE to "Spacious accessible restrooms with baby changing station.",
                exit = FeatureAvailability.AVAILABLE to "Level exits to both River Walk and Parking Plaza."
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            )
        )
    )

    val initialBarrierReports: List<BarrierReport> = listOf(
        BarrierReport(
            id = "barrier_sample_11",
            placeId = "place_11",
            stage = JourneyStageType.INTERNAL_MOVEMENT,
            title = "West Wing Elevator Maintenance (Sample Alert)",
            description = "West Wing passenger lift is temporarily out of service for motor inspection. East Wing elevator remains operational.",
            severity = BarrierSeverity.CRITICAL,
            status = BarrierReportStatus.CONFIRMED,
            reportedAtMillis = 1765700000000L,
            expiresAtMillis = Long.MAX_VALUE,
            timestampLabel = "Sample alert • Updated today",
            confirmationsCount = 4,
            disputesCount = 0,
            isSampleData = true
        ),
        BarrierReport(
            id = "barrier_sample_5",
            placeId = "place_5",
            stage = JourneyStageType.ENTRANCE,
            title = "East Gate Automatic Push-Plate Sensor (Sample Alert)",
            description = "One visitor reported slow door opening response; another noted manual staff assistance at entrance.",
            severity = BarrierSeverity.MODERATE,
            status = BarrierReportStatus.DISPUTED,
            reportedAtMillis = 1765650000000L,
            expiresAtMillis = Long.MAX_VALUE,
            timestampLabel = "Sample alert • Conflicting reports",
            confirmationsCount = 1,
            disputesCount = 1,
            isSampleData = true
        )
    )

    val initialReviews: List<Review> = listOf(
        Review(
            id = "rev_101",
            placeId = "place_1",
            authorName = "Marcus Vance",
            authorRole = "Power Wheelchair User",
            timestamp = "2 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 5,
            comment = "Genuinely one of the smoothest transit hubs in the city. The gap between platform and train was under 2 inches. Elevators are big enough for two chairs and quick. Restroom was clean and spacious.",
            verifiedVisit = true,
            helpfulCount = 18
        ),
        Review(
            id = "rev_102",
            placeId = "place_1",
            authorName = "Eleanor Ross",
            authorRole = "Low Vision (Guide Dog Handler)",
            timestamp = "1 week ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 5,
            comment = "The yellow tactile tiles lead directly from the entrance turnstiles to the lift and platform edge. Voice cues in the lift are clear and loud without being jarring.",
            verifiedVisit = true,
            helpfulCount = 11
        ),
        Review(
            id = "rev_103",
            placeId = "place_1",
            authorName = "Devon Chen",
            authorRole = "Parent with Double Stroller",
            timestamp = "3 weeks ago",
            stepFreeRating = 4,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Navigating with two toddlers and a double stroller was very straightforward. Ample seating near Platform 3 to wait without blocking foot traffic.",
            verifiedVisit = true,
            helpfulCount = 6
        ),
        Review(
            id = "rev_201",
            placeId = "place_2",
            authorName = "Sofia Martinez",
            authorRole = "Manual Wheelchair User",
            timestamp = "3 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Ramps have very manageable slopes and non-slip textured surfaces. The staff immediately offered an accessibility gallery map. Elevators are quiet and smooth.",
            verifiedVisit = true,
            helpfulCount = 14
        ),
        Review(
            id = "rev_202",
            placeId = "place_2",
            authorName = "Arthur Pendelton",
            authorRole = "Senior Citizen (Cane)",
            timestamp = "2 weeks ago",
            stepFreeRating = 4,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 3,
            wayfindingRating = 4,
            comment = "The galleries are huge! I wish there were a few more resting benches between galleries 4 and 6, but overall the floor transition is completely level.",
            verifiedVisit = true,
            helpfulCount = 8
        ),
        Review(
            id = "rev_301",
            placeId = "place_3",
            authorName = "Clara Gomez",
            authorRole = "Power Wheelchair User",
            timestamp = "5 days ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "Super flat paths along the water. The asphalt is smooth without bumps or roots. Plenty of shaded benches every few minutes of walking.",
            verifiedVisit = true,
            helpfulCount = 9
        ),
        Review(
            id = "rev_401",
            placeId = "place_4",
            authorName = "Rachel Kim",
            authorRole = "Accessibility Advocate",
            timestamp = "1 day ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 5,
            seatingRating = 5,
            wayfindingRating = 5,
            comment = "Gold standard! The Changing Places adult changing table on the ground floor is a game changer for families. Automatic push buttons everywhere and height adjustable desks.",
            verifiedVisit = true,
            helpfulCount = 27
        ),
        Review(
            id = "rev_402",
            placeId = "place_4",
            authorName = "David Thorne",
            authorRole = "Manual Wheelchair User",
            timestamp = "10 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Book aisles are wide enough to turn around easily. Lift button controls are illuminated and at accessible reach height.",
            verifiedVisit = true,
            helpfulCount = 12
        ),
        Review(
            id = "rev_501",
            placeId = "place_5",
            authorName = "Gregory Bell",
            authorRole = "Manual Wheelchair User",
            timestamp = "4 days ago",
            stepFreeRating = 3,
            liftsRating = 3,
            washroomsRating = 3,
            seatingRating = 4,
            wayfindingRating = 3,
            comment = "Important tip: DO NOT use the West entrance — there are three steep steps without handrails! Always enter through the East Gate where the ramp is installed. Inside is charming but floor has some bumps.",
            verifiedVisit = true,
            helpfulCount = 33
        ),
        Review(
            id = "rev_601",
            placeId = "place_6",
            authorName = "Fatima Al-Mansoor",
            authorRole = "Healthcare Worker & Caregiver",
            timestamp = "1 week ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 5,
            seatingRating = 5,
            wayfindingRating = 5,
            comment = "Flawless accessibility as expected for a new medical wing. Drop-off zone is flush with the curb. Floor guidance lines make navigation stress-free.",
            verifiedVisit = true,
            helpfulCount = 16
        ),
        Review(
            id = "rev_701",
            placeId = "place_7",
            authorName = "Julian Becker",
            authorRole = "Deaf / Hard of Hearing",
            timestamp = "6 days ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "The hearing induction loop had zero static and synched instantly with my T-coil. Wheelchair spots have prime viewing angles, not tucked off in the corner.",
            verifiedVisit = true,
            helpfulCount = 15
        ),
        Review(
            id = "rev_801",
            placeId = "place_8",
            authorName = "Kavita Nair",
            authorRole = "Adaptive Sports Athlete",
            timestamp = "3 days ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Pool hoist was operational and the lifeguard was trained on it without any awkward waiting. Wide locker room stalls with roll-in benches.",
            verifiedVisit = true,
            helpfulCount = 13
        ),
        Review(
            id = "rev_901",
            placeId = "place_9",
            authorName = "Timothy Walsh",
            authorRole = "Power Wheelchair User",
            timestamp = "4 days ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "The hydraulic gangway was completely level with the catamaran ferry deck. Friendly crew assisted with priority boarding.",
            verifiedVisit = true,
            helpfulCount = 8
        ),
        Review(
            id = "rev_1001",
            placeId = "place_10",
            authorName = "Grace Holloway",
            authorRole = "Senior Citizen (Walker)",
            timestamp = "1 week ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "Borrowing the complimentary electric mobility scooter made exploring the palm house a joy. Benches everywhere among orchids.",
            verifiedVisit = true,
            helpfulCount = 19
        ),
        Review(
            id = "rev_1101",
            placeId = "place_11",
            authorName = "Samuel Wright",
            authorRole = "Manual Wheelchair User",
            timestamp = "5 days ago",
            stepFreeRating = 4,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Use the West entrance ramp rather than the Grand Staircase. Elevators are vintage but fully functional with Braille floor plates.",
            verifiedVisit = true,
            helpfulCount = 10
        ),
        Review(
            id = "rev_1201",
            placeId = "place_12",
            authorName = "Maya Patel",
            authorRole = "Sensory / Neurodivergent Advocate",
            timestamp = "3 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 5,
            comment = "The sensory breakout room with quiet lighting and noise-cancelling headsets was a lifesaver. Planetarium companion spots are roomy.",
            verifiedVisit = true,
            helpfulCount = 21
        ),
        Review(
            id = "rev_1301",
            placeId = "place_13",
            authorName = "Jordan Reed",
            authorRole = "Power Wheelchair User",
            timestamp = "2 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Great motorized height-adjustable desks. Fast elevators between floors and lowered dining hall service counters.",
            verifiedVisit = true,
            helpfulCount = 14
        ),
        Review(
            id = "rev_1401",
            placeId = "place_14",
            authorName = "Elena Brody",
            authorRole = "Deaf / Hard of Hearing",
            timestamp = "6 days ago",
            stepFreeRating = 4,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "Closed caption display cups are available on request and fit in the cup holder seamlessly. Comfortable level seating.",
            verifiedVisit = true,
            helpfulCount = 9
        ),
        Review(
            id = "rev_1501",
            placeId = "place_15",
            authorName = "Liam Gallagher",
            authorRole = "Manual Wheelchair User",
            timestamp = "1 day ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 5,
            seatingRating = 4,
            wayfindingRating = 4,
            comment = "Polished concrete without bumps makes wheeling through the food stalls effortless. Low counters at every vendor.",
            verifiedVisit = true,
            helpfulCount = 12
        )
    )

    val prayagrajSamplePlaces: List<Place> = listOf(
        Place(
            id = "prayagraj_1",
            name = "Prayagraj Junction Railway Station",
            category = "Transport Terminal",
            address = "Leader Road, Civil Lines Side",
            neighborhood = "Civil Lines",
            description = "Major rail junction featuring battery-operated divyangjan carts, wide entry ramps at Civil Lines concourse, and platform elevators.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Step-free ramped access from Civil Lines drop-off bay",
                "Divyangjan accessible elevators linking Platforms 1–6",
                "Wheelchair battery cart assistance desk at Concourse Gate 1",
                "Accessible washroom near Executive Waiting Lounge"
            ),
            openingHours = "24 Hours Daily",
            imageDrawableRes = R.drawable.img_transit_hub_1791713415968,
            mapX = 0.42f,
            mapY = 0.56f,
            lat = 25.4446,
            lng = 81.8256,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "High during express departures (75–84 dB)",
                lightingCondition = "Bright overhead concourse illumination",
                crowdingLevel = "Busy morning & evening peaks",
                quietSpaceAvailable = false,
                sensoryNotes = "Civil Lines Executive Lounge offers calmer indoor seating away from platform crowds."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_transit_hub_1791713415968,
                parking = FeatureAvailability.AVAILABLE to "Dedicated divyangjan drop-off lane outside Civil Lines Gate.",
                approach = FeatureAvailability.AVAILABLE to "Level paved portico with wide curb ramp.",
                entrance = FeatureAvailability.AVAILABLE to "Wide concourse arches with zero threshold.",
                reception = FeatureAvailability.AVAILABLE to "Sahyog assistance counter & accessible ticket window.",
                internal = FeatureAvailability.AVAILABLE to "Foot-over-bridge lifts operational on Platforms 1 to 6.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible toilet beside Main Waiting Hall.",
                exit = FeatureAvailability.AVAILABLE to "Step-free Civil Lines ramp exit.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_2",
            name = "Swaroop Rani Nehru (SRN) Hospital Pavilion",
            category = "Hospital & Healthcare",
            address = "Mahatma Gandhi Marg, George Town",
            neighborhood = "George Town",
            description = "Regional teaching hospital outpatient block with covered ambulance/wheelchair drop-off, wide stretcher lifts, and low registration windows.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Flush ambulance and wheelchair drop-off porch",
                "Dual hospital-grade stretcher & wheelchair elevators",
                "Wheelchair loan counter at Outpatient Block Reception",
                "Wide accessible washrooms on Ground & First Floors"
            ),
            openingHours = "24 Hours Emergency • OPD 8:00 AM – 2:00 PM",
            imageDrawableRes = R.drawable.img_hospital_pavilion_1791716977552,
            mapX = 0.60f,
            mapY = 0.48f,
            lat = 25.4488,
            lng = 81.8492,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Moderate outpatient lobby; calmer upper clinics",
                lightingCondition = "Bright clinical lighting",
                crowdingLevel = "Busy 9 AM – 12 PM; quieter afternoons",
                quietSpaceAvailable = true,
                sensoryNotes = "Patient counseling room on Level 1 provides quiet seating."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_hospital_pavilion_1791716977552,
                parking = FeatureAvailability.AVAILABLE to "Reserved accessible drop-off directly under OPD portico.",
                approach = FeatureAvailability.AVAILABLE to "Gradual 1:18 concrete ramp with dual handrails.",
                entrance = FeatureAvailability.AVAILABLE to "Wide double doors kept open during OPD hours.",
                reception = FeatureAvailability.AVAILABLE to "Accessible wheelchair desk & token display screen.",
                internal = FeatureAvailability.AVAILABLE to "Wide corridors and dual stretcher elevators.",
                washrooms = FeatureAvailability.AVAILABLE to "Grab-rail equipped accessible washrooms on Ground Floor.",
                exit = FeatureAvailability.AVAILABLE to "Step-free Pharmacy Wing exit.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_3",
            name = "Chandra Shekhar Azad Park (Company Bagh)",
            category = "City Park",
            address = "Kamla Nehru Road, George Town",
            neighborhood = "George Town",
            description = "Expansive heritage public park with paved shaded walking loops, gentle entry ramps at Gate 2, and abundant rest benches.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS
            ),
            amenityDetails = listOf(
                "Wide level tarmac walking paths shaded by banyan avenues",
                "Benches with armrests spaced every 70 meters",
                "Step-free entry ramp via Gate 2 (Museum Side)",
                "Accessible public washroom block near Gate 2 garden"
            ),
            openingHours = "5:30 AM – 8:30 PM Daily",
            imageDrawableRes = R.drawable.img_waterfront_park_1791713462668,
            mapX = 0.56f,
            mapY = 0.34f,
            lat = 25.4526,
            lng = 81.8439,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Peaceful birdsong and shaded lawns",
                lightingCondition = "Dappled daylight beneath tree canopy",
                crowdingLevel = "Calm midday; brisk walkers 6–8 AM",
                quietSpaceAvailable = true,
                sensoryNotes = "Victoria Memorial lawn interior is calm and spacious."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_waterfront_park_1791713462668,
                parking = FeatureAvailability.AVAILABLE to "Accessible roadside bays beside Gate 2 Museum approach.",
                approach = FeatureAvailability.AVAILABLE to "Flush paved walkway leading into park loop.",
                entrance = FeatureAvailability.AVAILABLE to "Wide ramped pedestrian portal at Gate 2.",
                reception = FeatureAvailability.AVAILABLE to "Park security kiosk with bilingual directional boards.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Flat single-level park avenues throughout.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible washroom cabin near Gate 2.",
                exit = FeatureAvailability.AVAILABLE to "Step-free Gate 2 and Library Gate exits.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNAVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNKNOWN,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_4",
            name = "Allahabad Museum & Thornhill Library",
            category = "Museum & Education",
            address = "Chandrashekhar Azad Park Campus",
            neighborhood = "Kamla Nehru Road",
            description = "National museum & adjacent public library wing offering ramped gallery access, calm study rooms, and accessible exhibition halls.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Wide stone entry ramp leading directly to Central Foyer",
                "Wheelchairs available free on request at Ticket Counter",
                "Smooth level Ground Floor sculpture & freedom movement galleries",
                "Quiet air-conditioned Library reading zone"
            ),
            openingHours = "10:00 AM – 5:00 PM (Tue–Sun)",
            imageDrawableRes = R.drawable.img_art_museum_1791713436963,
            mapX = 0.59f,
            mapY = 0.30f,
            lat = 25.4547,
            lng = 81.8466,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Very calm museum galleries (<48 dB)",
                lightingCondition = "Controlled warm gallery spotlights",
                crowdingLevel = "Low crowding most weekdays",
                quietSpaceAvailable = true,
                sensoryNotes = "Reading room and gallery benches provide calm rest options."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_art_museum_1791713436963,
                parking = FeatureAvailability.AVAILABLE to "Level forecourt drop-off beside museum foyer.",
                approach = FeatureAvailability.AVAILABLE to "Paved garden forecourt leading to main ramp.",
                entrance = FeatureAvailability.AVAILABLE to "1:18 portico ramp with wide double entrance doors.",
                reception = FeatureAvailability.AVAILABLE to "Ticket desk with bilingual signage and loaner chairs.",
                internal = FeatureAvailability.AVAILABLE to "Level marble gallery floors + passenger elevator.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible restroom inside Central Courtyard wing.",
                exit = FeatureAvailability.AVAILABLE to "Exit via same portico ramp.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.UNKNOWN,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_5",
            name = "Civil Lines Subhash Chowk Shopping Plaza",
            category = "Shopping Plaza",
            address = "Mahatma Gandhi Marg, Civil Lines",
            neighborhood = "Civil Lines",
            description = "Central shopping complex and civic promenade with ramped anchor store entries, though select older side arcades still have single steps.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.SEATING
            ),
            amenityDetails = listOf(
                "Main MG Marg Plaza level pedestrian apron with curb ramps",
                "Elevator access inside Anchor Retail Atrium",
                "Shaded plaza seating along central walkway"
            ),
            openingHours = "10:30 AM – 9:30 PM Daily",
            imageDrawableRes = R.drawable.img_historic_arcade_1791716947902,
            mapX = 0.47f,
            mapY = 0.44f,
            lat = 25.4508,
            lng = 81.8351,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Lively commercial street ambiance",
                lightingCondition = "Bright shopfront lighting",
                crowdingLevel = "Busy evenings 6–9 PM",
                quietSpaceAvailable = false,
                sensoryNotes = "Morning hours before noon are calmest for step-free shopping."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_historic_arcade_1791716947902,
                parking = FeatureAvailability.AVAILABLE to "Drop-off bay along MG Marg North edge.",
                approach = FeatureAvailability.AVAILABLE to "Wide paved commercial promenade.",
                entrance = FeatureAvailability.AVAILABLE to "Main central plaza entrance is ramped; side alleys vary.",
                reception = FeatureAvailability.UNAVAILABLE to "No central concierge desk.",
                internal = FeatureAvailability.AVAILABLE to "Anchor atrium elevator active.",
                washrooms = FeatureAvailability.UNAVAILABLE to "Compact upper-floor stalls; no full roll-in stall confirmed.",
                exit = FeatureAvailability.AVAILABLE to "Flush MG Marg exit.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.UNAVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNAVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.UNAVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_6",
            name = "Triveni Sangam Accessible Promenade",
            category = "Public Park & Cultural Promenade",
            address = "Sangam Ghat Road, Daraganj",
            neighborhood = "Sangam Area",
            description = "Paved riverfront viewing deck and civic service pavilion offering gradual access ramps and shaded rest seating.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Interlocking paved boardwalk along upper Sangam Promenade",
                "Ramped viewing terrace overlooking confluence",
                "Accessible civic washroom block at Promenade Plaza"
            ),
            openingHours = "5:00 AM – 9:00 PM Daily",
            imageDrawableRes = R.drawable.img_ferry_pier_1791719313054,
            mapX = 0.84f,
            mapY = 0.66f,
            lat = 25.4249,
            lng = 81.8832,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Open riverside breeze; busy during festival mornings",
                lightingCondition = "Open daylight & solar promenade lamps",
                crowdingLevel = "Moderate weekdays; crowded on auspicious days",
                quietSpaceAvailable = false,
                sensoryNotes = "Upper terrace West Pavilion offers calmer shaded seating."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_ferry_pier_1791719313054,
                parking = FeatureAvailability.AVAILABLE to "Drop-off zone near Upper Sangam Plaza.",
                approach = FeatureAvailability.AVAILABLE to "Wide paved approach road to upper terrace.",
                entrance = FeatureAvailability.TEMPORARILY_UNAVAILABLE to "Temporary sandbag resurfacing along East Jetty path.",
                reception = FeatureAvailability.AVAILABLE to "Public Services assistance booth at plaza.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level promenade deck.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible portable civic washroom suite.",
                exit = FeatureAvailability.AVAILABLE to "Upper plaza paved exit.",
                updated = "Sample data • Verified Jan 2026",
                entranceBarrier = "East Jetty temporary resurfacing active"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNAVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNKNOWN,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.UNAVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_7",
            name = "El Chico Heritage Restaurant & Café",
            category = "Restaurant & Dining",
            address = "24 Mahatma Gandhi Marg, Civil Lines",
            neighborhood = "Civil Lines",
            description = "Established Civil Lines dining room offering ground-level ramped entrance, spacious table clearance, and attentive counter assistance.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS
            ),
            amenityDetails = listOf(
                "Zero-step side ramp entry into main dining hall",
                "Wheelchair-clearance dining tables (74cm under-table height)",
                "Ground-floor accessible washroom"
            ),
            openingHours = "11:00 AM – 11:00 PM Daily",
            imageDrawableRes = R.drawable.img_historic_arcade_1791716947902,
            mapX = 0.44f,
            mapY = 0.47f,
            lat = 25.4492,
            lng = 81.8328,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Calm lunch hours; lively family dinners",
                lightingCondition = "Warm indoor restaurant lighting",
                crowdingLevel = "Moderate",
                quietSpaceAvailable = true,
                sensoryNotes = "Corner booth seating near the garden window is quieter."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_historic_arcade_1791716947902,
                parking = FeatureAvailability.AVAILABLE to "Level forecourt drop-off beside front porch.",
                approach = FeatureAvailability.AVAILABLE to "Smooth tiled approach to side ramp.",
                entrance = FeatureAvailability.AVAILABLE to "Ramped wide main dining door.",
                reception = FeatureAvailability.AVAILABLE to "Host desk immediately inside entry.",
                internal = FeatureAvailability.NOT_APPLICABLE to "Single-level main dining room.",
                washrooms = FeatureAvailability.AVAILABLE to "Step-free washroom with grab bar on Ground Floor.",
                exit = FeatureAvailability.AVAILABLE to "Step-free exit via ramp.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.UNKNOWN,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.UNKNOWN,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.NOT_APPLICABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        ),
        Place(
            id = "prayagraj_8",
            name = "Kanha Shyam Accessible Residency",
            category = "Hotel & Hospitality",
            address = "22 Strachey Road, Civil Lines",
            neighborhood = "Civil Lines",
            description = "Full-service Civil Lines hotel with step-free porte-cochere lobby, elevator access to accessible guest suites, and roll-in shower rooms.",
            supportedTags = setOf(
                AccessibilityCategory.STEP_FREE,
                AccessibilityCategory.LIFTS,
                AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                AccessibilityCategory.SEATING,
                AccessibilityCategory.WAYFINDING
            ),
            amenityDetails = listOf(
                "Covered flush drop-off porch & automatic glass lobby doors",
                "Spacious guest elevators with Braille panels",
                "Roll-in shower accessible rooms on Floor 1",
                "Quiet lobby tea lounge"
            ),
            openingHours = "24 Hours Reception",
            imageDrawableRes = R.drawable.img_symphony_hall_1791717005320,
            mapX = 0.50f,
            mapY = 0.42f,
            lat = 25.4519,
            lng = 81.8388,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Quiet soundproofed lobby and rooms",
                lightingCondition = "Soft warm indirect hotel lighting",
                crowdingLevel = "Low to moderate",
                quietSpaceAvailable = true,
                sensoryNotes = "Calm lobby lounge beside courtyard garden."
            ),
            journeyStages = buildJourney(
                img = R.drawable.img_symphony_hall_1791717005320,
                parking = FeatureAvailability.AVAILABLE to "Accessible valet & porch drop-off.",
                approach = FeatureAvailability.AVAILABLE to "Smooth granite driveway and porch.",
                entrance = FeatureAvailability.AVAILABLE to "Automated glass sliding doors.",
                reception = FeatureAvailability.AVAILABLE to "Seated check-in option and hearing assistance.",
                internal = FeatureAvailability.AVAILABLE to "2 wide passenger lifts with Braille floor buttons.",
                washrooms = FeatureAvailability.AVAILABLE to "Accessible lobby washroom and roll-in guest baths.",
                exit = FeatureAvailability.AVAILABLE to "Level main lobby exit.",
                updated = "Sample data • Verified Jan 2026"
            ),
            supportedRequirements = mapOf(
                RequirementKey.STEP_FREE_ENTRY to FeatureAvailability.AVAILABLE,
                RequirementKey.WIDE_DOORWAYS_90CM to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_LIFT to FeatureAvailability.AVAILABLE,
                RequirementKey.ROLL_IN_WASHROOM to FeatureAvailability.AVAILABLE,
                RequirementKey.FAMILY_CHANGING_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.STROLLER_PARKING_WIDE_AISLES to FeatureAvailability.AVAILABLE,
                RequirementKey.HEARING_LOOP to FeatureAvailability.AVAILABLE,
                RequirementKey.VISUAL_CAPTIONS_SIGNAGE to FeatureAvailability.AVAILABLE,
                RequirementKey.TACTILE_PAVING_BRAILLE to FeatureAvailability.AVAILABLE,
                RequirementKey.AUDIO_ANNOUNCEMENTS to FeatureAvailability.AVAILABLE,
                RequirementKey.QUIET_SENSORY_SPACE to FeatureAvailability.AVAILABLE,
                RequirementKey.LOW_GLARE_LIGHTING to FeatureAvailability.AVAILABLE,
                RequirementKey.REST_SEATING_INTERVALS to FeatureAvailability.AVAILABLE,
                RequirementKey.ACCESSIBLE_PARKING_DROP_OFF to FeatureAvailability.AVAILABLE
            ),
            isSampleData = true,
            cityId = "prayagraj"
        )
    )

    val prayagrajBarrierReports: List<BarrierReport> = listOf(
        BarrierReport(
            id = "barrier_prayagraj_1",
            placeId = "prayagraj_6",
            stage = JourneyStageType.ENTRANCE,
            title = "East Jetty temporary resurfacing",
            description = "Sample notice: Use the paved West Pavilion ramp while East Jetty stones are leveled.",
            severity = BarrierSeverity.MODERATE,
            status = BarrierReportStatus.ACTIVE,
            reportedAtMillis = 1765700000000L,
            expiresAtMillis = Long.MAX_VALUE,
            timestampLabel = "Sample alert • Temporary diversion",
            confirmationsCount = 2,
            disputesCount = 0,
            isSampleData = true
        )
    )

    val prayagrajReviews: List<Review> = listOf(
        Review(
            id = "rev_pry_1",
            placeId = "prayagraj_1",
            authorName = "Ananya Verma",
            authorRole = "Manual Wheelchair User",
            timestamp = "3 days ago",
            stepFreeRating = 4,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 5,
            comment = "Entering from Civil Lines Gate was smooth, and the battery divyangjan cart took us straight to the Platform 3 elevator.",
            verifiedVisit = true,
            helpfulCount = 14
        ),
        Review(
            id = "rev_pry_2",
            placeId = "prayagraj_2",
            authorName = "Dr. Rajesh Tiwari",
            authorRole = "Caregiver",
            timestamp = "5 days ago",
            stepFreeRating = 5,
            liftsRating = 5,
            washroomsRating = 4,
            seatingRating = 4,
            wayfindingRating = 5,
            comment = "Outpatient ramp gradient is comfortable and wheelchairs were readily available at reception.",
            verifiedVisit = true,
            helpfulCount = 11
        ),
        Review(
            id = "rev_pry_3",
            placeId = "prayagraj_3",
            authorName = "Meera Shukla",
            authorRole = "Senior Citizen (Walker)",
            timestamp = "1 week ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 4,
            comment = "Shaded benches every short walk along Company Bagh paths. Gate 2 ramp makes morning visits effortless.",
            verifiedVisit = true,
            helpfulCount = 9
        ),
        Review(
            id = "rev_pry_4",
            placeId = "prayagraj_4",
            authorName = "Sandeep Mishra",
            authorRole = "Low Vision Visitor",
            timestamp = "4 days ago",
            stepFreeRating = 5,
            liftsRating = 4,
            washroomsRating = 4,
            seatingRating = 5,
            wayfindingRating = 5,
            comment = "Calm gallery acoustics and clear signage. Library reading room is wonderfully quiet.",
            verifiedVisit = true,
            helpfulCount = 7
        )
    )
}

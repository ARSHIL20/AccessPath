package com.example.data

import com.example.R
import com.example.data.local.AccessPathDao
import com.example.data.local.BookmarkedPlaceEntity
import com.example.data.local.HelpfulReviewMarkEntity
import com.example.data.local.RoomMappers.toDomain
import com.example.data.local.RoomMappers.toEntity
import com.example.data.local.RoomMappers.toUserEntity
import com.example.model.ADD_VENUE_ACCESSIBILITY_FEATURES
import com.example.model.AddVenueFormPayload
import com.example.model.AccessibilityCategory
import com.example.model.AiSummary
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.CanIVisitEngine
import com.example.model.DefaultPassports
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageInfo
import com.example.model.JourneyStageType
import com.example.model.PassportProfile
import com.example.model.Place
import com.example.model.PlaceWithStats
import com.example.model.RequirementKey
import com.example.model.Review
import com.example.model.SavedVisitPlan
import com.example.model.SensoryProfileDetails
import com.example.model.VisitChecklistItem
import com.example.data.remote.FirestoreSyncRepository
import com.example.model.SupportedCities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class AccessPathRepository(
    private val geminiService: GeminiAiService = GeminiAiService(),
    private val dao: AccessPathDao? = null,
    private val firestoreSync: FirestoreSyncRepository? = null
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val allSamplePlaces: List<Place> =
        SamplePlacesData.initialPlaces + SamplePlacesData.prayagrajSamplePlaces
    private val allSampleReviews: List<Review> =
        SamplePlacesData.initialReviews + SamplePlacesData.prayagrajReviews
    private val allSampleBarriers: List<BarrierReport> =
        SamplePlacesData.initialBarrierReports + SamplePlacesData.prayagrajBarrierReports

    private val placesState = MutableStateFlow(allSamplePlaces)
    private val reviewsState = MutableStateFlow(allSampleReviews)
    private val barrierReportsState = MutableStateFlow(allSampleBarriers)
    private val visitPlansState = MutableStateFlow<Map<String, SavedVisitPlan>>(emptyMap())
    private val aiSummariesState = MutableStateFlow<Map<String, AiSummary>>(emptyMap())
    private val entranceStepOverrides = MutableStateFlow<Map<String, FeatureAvailability>>(emptyMap())

    @Volatile
    private var activeUid: String? = null
    private var cloudSyncJob: Job? = null

    init {
        if (dao != null) {
            repoScope.launch {
                val existingIds = mutableSetOf<String>()
                // Seed any missing sample barrier reports into local Room cache
                if (dao.getBarrierReportCount() == 0) {
                    allSampleBarriers.forEach { report ->
                        dao.upsertBarrierReport(report.toEntity())
                    }
                } else {
                    SamplePlacesData.prayagrajBarrierReports.forEach { report ->
                        if (existingIds.add(report.id)) {
                            dao.upsertBarrierReport(report.toEntity())
                        }
                    }
                }
            }

            repoScope.launch {
                combine(
                    dao.observeBookmarks(),
                    dao.observeUserPlaces(),
                    entranceStepOverrides
                ) { bookmarks, userPlaces, overrides ->
                    val bookmarkIds = bookmarks.map { it.placeId }.toSet()
                    val customPlaces = userPlaces.map { it.toDomain() }
                    (customPlaces + allSamplePlaces).map { place ->
                        val stepOverride = overrides[place.id]
                        val updatedReqs = if (stepOverride != null) {
                            place.supportedRequirements + (RequirementKey.STEP_FREE_ENTRY to stepOverride)
                        } else {
                            place.supportedRequirements
                        }
                        val updatedStages = if (stepOverride != null) {
                            place.journeyStages.map { st ->
                                if (st.stage == JourneyStageType.ENTRANCE) {
                                    st.copy(
                                        availability = stepOverride,
                                        lastUpdatedLabel = "Confirmed today"
                                    )
                                } else st
                            }
                        } else {
                            place.journeyStages
                        }
                        place.copy(
                            isBookmarked = bookmarkIds.contains(place.id),
                            supportedRequirements = updatedReqs,
                            journeyStages = updatedStages
                        )
                    }
                }.collect { mergedPlaces ->
                    placesState.value = mergedPlaces
                }
            }

            repoScope.launch {
                combine(
                    dao.observeUserReviews(),
                    dao.observeHelpfulMarks()
                ) { userReviews, helpfulMarks ->
                    val marksById = helpfulMarks.associateBy { it.reviewId }
                    val merged = userReviews.map { it.toDomain() } + allSampleReviews
                    merged.map { rev ->
                        val mark = marksById[rev.id]
                        if (mark != null) {
                            rev.copy(
                                helpfulCount = (rev.helpfulCount + mark.delta).coerceAtLeast(0),
                                isHelpfulMarkedByMe = mark.markedByMe
                            )
                        } else {
                            rev
                        }
                    }
                }.collect { mergedReviews ->
                    reviewsState.value = mergedReviews
                }
            }

            repoScope.launch {
                dao.observeBarrierReports().collect { entities ->
                    val entityIds = entities.map { it.id }.toSet()
                    val missingSamples = allSampleBarriers.filterNot { entityIds.contains(it.id) }
                    barrierReportsState.value = entities.map { it.toDomain() } + missingSamples
                }
            }

            repoScope.launch {
                dao.observeSavedVisitPlans().collect { entities ->
                    visitPlansState.value = entities.associate { it.placeId to it.toDomain() }
                }
            }

            repoScope.launch {
                dao.observeAiSummaries().collect { entities ->
                    aiSummariesState.value = entities.associate { it.placeId to it.toDomain() }
                }
            }
        }
    }

    fun bindAuthenticatedUser(uid: String?) {
        if (activeUid == uid && cloudSyncJob?.isActive == true) return
        activeUid = uid
        cloudSyncJob?.cancel()
        if (uid == null) {
            visitPlansState.value = emptyMap()
            placesState.value = placesState.value.map { place ->
                if (place.isBookmarked) place.copy(isBookmarked = false) else place
            }
            return
        }
        if (firestoreSync == null) return

        cloudSyncJob = repoScope.launch {
            launch {
                firestoreSync.observeBookmarks(uid).collect { remoteIds ->
                    val d = dao
                    if (d != null) {
                        remoteIds.forEach { placeId ->
                            d.insertBookmark(BookmarkedPlaceEntity(placeId))
                        }
                    } else {
                        placesState.value = placesState.value.map { place ->
                            if (remoteIds.contains(place.id)) place.copy(isBookmarked = true) else place
                        }
                    }
                }
            }
            launch {
                firestoreSync.observeVisitPlans(uid).collect { plans ->
                    plans.forEach { plan ->
                        visitPlansState.value = visitPlansState.value + (plan.placeId to plan)
                        dao?.upsertVisitPlan(plan.toEntity())
                    }
                }
            }
            launch {
                firestoreSync.observeCommunityVenues().collect { remoteVenues ->
                    if (remoteVenues.isNotEmpty()) {
                        remoteVenues.forEach { place ->
                            dao?.insertUserPlace(place.toUserEntity())
                        }
                        val existingIds = placesState.value.map { it.id }.toSet()
                        val additions = remoteVenues.filterNot { existingIds.contains(it.id) }
                        if (additions.isNotEmpty()) {
                            placesState.value = additions + placesState.value
                        }
                    }
                }
            }
            launch {
                firestoreSync.observeCommunityReviews().collect { remoteReviews ->
                    if (remoteReviews.isNotEmpty()) {
                        remoteReviews.forEach { rev ->
                            dao?.insertUserReview(rev.toEntity())
                        }
                        val existingIds = reviewsState.value.map { it.id }.toSet()
                        val additions = remoteReviews.filterNot { existingIds.contains(it.id) }
                        if (additions.isNotEmpty()) {
                            reviewsState.value = additions + reviewsState.value
                        }
                    }
                }
            }
            launch {
                firestoreSync.observeBarrierReports().collect { remoteBarriers ->
                    if (remoteBarriers.isNotEmpty()) {
                        remoteBarriers.forEach { report ->
                            dao?.upsertBarrierReport(report.toEntity())
                        }
                        val existingIds = barrierReportsState.value.map { it.id }.toSet()
                        val additions = remoteBarriers.filterNot { existingIds.contains(it.id) }
                        if (additions.isNotEmpty()) {
                            barrierReportsState.value = additions + barrierReportsState.value
                        }
                    }
                }
            }
        }
    }

    fun observeAllPlacesWithStats(
        passportProfileFlow: Flow<PassportProfile> = flowOf(DefaultPassports.initialPassport.activeProfile)
    ): Flow<List<PlaceWithStats>> {
        return combine(
            placesState,
            reviewsState,
            barrierReportsState,
            visitPlansState,
            aiSummariesState,
            passportProfileFlow
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val places = values[0] as List<Place>
            @Suppress("UNCHECKED_CAST")
            val reviews = values[1] as List<Review>
            @Suppress("UNCHECKED_CAST")
            val barriers = values[2] as List<BarrierReport>
            @Suppress("UNCHECKED_CAST")
            val plans = values[3] as Map<String, SavedVisitPlan>
            @Suppress("UNCHECKED_CAST")
            val summaries = values[4] as Map<String, AiSummary>
            val passportProfile = values[5] as PassportProfile

            places.map { place ->
                computeStats(
                    place = place,
                    reviews = reviews.filter { it.placeId == place.id },
                    barriers = barriers.filter { it.placeId == place.id },
                    visitPlan = plans[place.id],
                    aiSummary = summaries[place.id],
                    passportProfile = passportProfile
                )
            }
        }
    }

    val allPlacesWithStats: Flow<List<PlaceWithStats>> = observeAllPlacesWithStats()

    fun getPlaceDetails(placeId: String): Flow<PlaceWithStats?> {
        return allPlacesWithStats.map { list -> list.find { it.place.id == placeId } }
    }

    suspend fun addReview(
        placeId: String,
        authorName: String,
        authorRole: String,
        stepFreeRating: Int,
        liftsRating: Int,
        washroomsRating: Int,
        seatingRating: Int,
        wayfindingRating: Int,
        comment: String
    ): Review {
        val newReview = Review(
            id = "rev_" + UUID.randomUUID().toString().take(8),
            placeId = placeId,
            authorName = authorName.ifBlank { "Community Contributor" },
            authorRole = authorRole.ifBlank { "Community Visitor" },
            timestamp = "Just now",
            stepFreeRating = stepFreeRating.coerceIn(1, 5),
            liftsRating = liftsRating.coerceIn(1, 5),
            washroomsRating = washroomsRating.coerceIn(1, 5),
            seatingRating = seatingRating.coerceIn(1, 5),
            wayfindingRating = wayfindingRating.coerceIn(1, 5),
            comment = comment.trim(),
            verifiedVisit = true,
            helpfulCount = 0
        )

        reviewsState.value = listOf(newReview) + reviewsState.value
        invalidateAiSummary(placeId)

        dao?.insertUserReview(newReview.toEntity())
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.publishReview(uid, newReview)
            }
        }
        return newReview
    }

    fun submitQuickStepCheck(placeId: String, hasStepsAtEntrance: Boolean?) {
        val availability = when (hasStepsAtEntrance) {
            false -> FeatureAvailability.AVAILABLE
            true -> FeatureAvailability.UNAVAILABLE
            null -> FeatureAvailability.UNKNOWN
        }
        entranceStepOverrides.value = entranceStepOverrides.value + (placeId to availability)
        placesState.value = placesState.value.map { place ->
            if (place.id == placeId) {
                val nextReqs = place.supportedRequirements + (RequirementKey.STEP_FREE_ENTRY to availability)
                val nextStages = if (place.journeyStages.any { it.stage == JourneyStageType.ENTRANCE }) {
                    place.journeyStages.map { stage ->
                        if (stage.stage == JourneyStageType.ENTRANCE) {
                            stage.copy(
                                availability = availability,
                                evidence = when (hasStepsAtEntrance) {
                                    false -> "Community quick check: No entrance steps reported"
                                    true -> "Community quick check: Steps reported at entrance"
                                    null -> "Quick check submitted as Not sure"
                                },
                                lastUpdatedLabel = "Confirmed today"
                            )
                        } else stage
                    }
                } else {
                    place.journeyStages
                }
                place.copy(supportedRequirements = nextReqs, journeyStages = nextStages)
            } else {
                place
            }
        }
        invalidateAiSummary(placeId)
    }

    fun toggleHelpfulReview(reviewId: String) {
        var newMarked = false
        var delta = 0
        reviewsState.value = reviewsState.value.map { review ->
            if (review.id == reviewId) {
                val wasMarked = review.isHelpfulMarkedByMe
                newMarked = !wasMarked
                delta = if (newMarked) 1 else -1
                review.copy(
                    helpfulCount = (review.helpfulCount + delta).coerceAtLeast(0),
                    isHelpfulMarkedByMe = newMarked
                )
            } else {
                review
            }
        }

        dao?.let { d ->
            repoScope.launch {
                d.upsertHelpfulMark(
                    HelpfulReviewMarkEntity(
                        reviewId = reviewId,
                        delta = if (newMarked) 1 else 0,
                        markedByMe = newMarked
                    )
                )
            }
        }
    }

    fun toggleBookmark(placeId: String): Boolean {
        val current = placesState.value.find { it.id == placeId }?.isBookmarked ?: false
        val target = !current
        setBookmark(placeId, target)
        return target
    }

    fun setBookmark(
        placeId: String,
        bookmarked: Boolean,
        onFailure: ((String) -> Unit)? = null
    ) {
        val previous = placesState.value.find { it.id == placeId }?.isBookmarked ?: return
        placesState.value = placesState.value.map { place ->
            if (place.id == placeId) place.copy(isBookmarked = bookmarked) else place
        }

        dao?.let { d ->
            repoScope.launch {
                runCatching {
                    if (bookmarked) {
                        d.insertBookmark(BookmarkedPlaceEntity(placeId))
                    } else {
                        d.deleteBookmark(placeId)
                    }
                }.onFailure { err ->
                    placesState.value = placesState.value.map { place ->
                        if (place.id == placeId) place.copy(isBookmarked = previous) else place
                    }
                    onFailure?.invoke(err.message ?: "Unable to update saved venue locally.")
                }
            }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                runCatching {
                    firestoreSync.setBookmark(uid, placeId, bookmarked)
                }.onFailure { err ->
                    placesState.value = placesState.value.map { place ->
                        if (place.id == placeId) place.copy(isBookmarked = previous) else place
                    }
                    onFailure?.invoke(err.message ?: "Cloud sync failed. Bookmark restored.")
                }
            }
        }
    }

    fun addNewPlace(
        name: String,
        category: String,
        address: String,
        neighborhood: String,
        description: String,
        tags: Set<AccessibilityCategory>,
        amenities: List<String>,
        hours: String,
        cityId: String = SupportedCities.SAN_FRANCISCO.id,
        lat: Double? = null,
        lng: Double? = null
    ): Place {
        val city = SupportedCities.byId(cityId)
        val resolvedLat = lat ?: city.centerLat
        val resolvedLng = lng ?: city.centerLng
        val imgRes = when {
            category.contains("Transit", ignoreCase = true) || category.contains("Station", ignoreCase = true) -> R.drawable.img_transit_hub_1791713415968
            category.contains("Hospital", ignoreCase = true) || category.contains("Health", ignoreCase = true) -> R.drawable.img_hospital_pavilion_1791716977552
            category.contains("Museum", ignoreCase = true) || category.contains("Art", ignoreCase = true) -> R.drawable.img_art_museum_1791713436963
            category.contains("Park", ignoreCase = true) || category.contains("Garden", ignoreCase = true) -> R.drawable.img_waterfront_park_1791713462668
            else -> R.drawable.img_public_library_1791713499087
        }

        val reqMap = buildMap<RequirementKey, FeatureAvailability> {
            put(
                RequirementKey.STEP_FREE_ENTRY,
                if (tags.contains(AccessibilityCategory.STEP_FREE)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            put(
                RequirementKey.WIDE_DOORWAYS_90CM,
                if (tags.contains(AccessibilityCategory.STEP_FREE)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            put(
                RequirementKey.ACCESSIBLE_LIFT,
                if (tags.contains(AccessibilityCategory.LIFTS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            put(
                RequirementKey.ROLL_IN_WASHROOM,
                if (tags.contains(AccessibilityCategory.ACCESSIBLE_WASHROOMS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            put(
                RequirementKey.REST_SEATING_INTERVALS,
                if (tags.contains(AccessibilityCategory.SEATING)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            put(
                RequirementKey.TACTILE_PAVING_BRAILLE,
                if (tags.contains(AccessibilityCategory.WAYFINDING)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN
            )
            if (amenities.any { it.contains("Hearing", ignoreCase = true) }) {
                put(RequirementKey.HEARING_LOOP, FeatureAvailability.AVAILABLE)
            }
        }

        val stages = listOf(
            JourneyStageInfo(
                stage = JourneyStageType.ENTRANCE,
                availability = if (tags.contains(AccessibilityCategory.STEP_FREE)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN,
                evidence = if (tags.contains(AccessibilityCategory.STEP_FREE)) "Step-free entry toggled on submission" else "Pending verification",
                photoRes = imgRes,
                lastUpdatedLabel = "Confirmed today",
                isSampleData = false
            ),
            JourneyStageInfo(
                stage = JourneyStageType.INTERNAL_MOVEMENT,
                availability = if (tags.contains(AccessibilityCategory.LIFTS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN,
                evidence = if (tags.contains(AccessibilityCategory.LIFTS)) "Lift access toggled on submission" else "Pending verification",
                photoRes = imgRes,
                lastUpdatedLabel = "Confirmed today",
                isSampleData = false
            ),
            JourneyStageInfo(
                stage = JourneyStageType.WASHROOMS,
                availability = if (tags.contains(AccessibilityCategory.ACCESSIBLE_WASHROOMS)) FeatureAvailability.AVAILABLE else FeatureAvailability.UNKNOWN,
                evidence = if (tags.contains(AccessibilityCategory.ACCESSIBLE_WASHROOMS)) "Accessible washroom toggled on submission" else "Pending verification",
                photoRes = imgRes,
                lastUpdatedLabel = "Confirmed today",
                isSampleData = false
            )
        )

        val newPlace = Place(
            id = "place_" + UUID.randomUUID().toString().take(8),
            name = name.trim(),
            category = category.trim().ifBlank { "Public Facility" },
            address = address.trim(),
            neighborhood = neighborhood.trim().ifBlank { city.shortName },
            description = description.trim(),
            supportedTags = tags,
            amenityDetails = amenities.ifEmpty { listOf("Entry accessibility details submitted by contributor") },
            openingHours = hours.trim().ifBlank { "Standard Public Hours" },
            imageDrawableRes = imgRes,
            lat = resolvedLat,
            lng = resolvedLng,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Not yet rated",
                lightingCondition = "Standard",
                crowdingLevel = "Not yet rated",
                quietSpaceAvailable = null,
                sensoryNotes = "Community-submitted venue; sensory details awaiting review."
            ),
            journeyStages = stages,
            supportedRequirements = reqMap,
            isSampleData = false,
            cityId = city.id
        )

        placesState.value = listOf(newPlace) + placesState.value
        dao?.let { d ->
            repoScope.launch {
                d.insertUserPlace(newPlace.toUserEntity())
            }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.publishCommunityVenue(uid, newPlace)
            }
        }
        return newPlace
    }

    fun addNewPlaceFromForm(
        payload: AddVenueFormPayload,
        cityId: String = SupportedCities.SAN_FRANCISCO.id
    ): Place {
        val city = SupportedCities.byId(cityId)
        val states = payload.featureStates

        val tags = buildSet {
            ADD_VENUE_ACCESSIBILITY_FEATURES.forEach { feature ->
                if (states[feature.id] == FeatureAvailability.AVAILABLE) {
                    feature.mappedCategory?.let { add(it) }
                }
            }
        }

        val amenities = buildList {
            ADD_VENUE_ACCESSIBILITY_FEATURES.forEach { feature ->
                when (states[feature.id]) {
                    FeatureAvailability.AVAILABLE -> add("${feature.label}: Available")
                    FeatureAvailability.UNAVAILABLE -> add("${feature.label}: Not available")
                    else -> Unit
                }
            }
            if (payload.barrierNotes.isNotBlank()) {
                add("Potential barriers: ${payload.barrierNotes.trim()}")
            }
        }

        val reqMap = buildMap<RequirementKey, FeatureAvailability> {
            fun stateOf(id: String): FeatureAvailability = states[id] ?: FeatureAvailability.UNKNOWN
            val entrance = when {
                stateOf("wheelchair_accessible_entrance") == FeatureAvailability.AVAILABLE ||
                    stateOf("step_free_entrance") == FeatureAvailability.AVAILABLE -> FeatureAvailability.AVAILABLE
                stateOf("wheelchair_accessible_entrance") == FeatureAvailability.UNAVAILABLE ||
                    stateOf("step_free_entrance") == FeatureAvailability.UNAVAILABLE -> FeatureAvailability.UNAVAILABLE
                else -> FeatureAvailability.UNKNOWN
            }
            put(RequirementKey.STEP_FREE_ENTRY, entrance)
            put(RequirementKey.WIDE_DOORWAYS_90CM, stateOf("wide_doorways"))
            put(RequirementKey.ACCESSIBLE_LIFT, stateOf("elevator_availability"))
            put(RequirementKey.ROLL_IN_WASHROOM, stateOf("accessible_washroom"))
            put(RequirementKey.REST_SEATING_INTERVALS, stateOf("seating_availability"))
            val vision = when {
                stateOf("tactile_pathways") == FeatureAvailability.AVAILABLE ||
                    stateOf("braille_signage") == FeatureAvailability.AVAILABLE -> FeatureAvailability.AVAILABLE
                stateOf("tactile_pathways") == FeatureAvailability.UNAVAILABLE &&
                    stateOf("braille_signage") == FeatureAvailability.UNAVAILABLE -> FeatureAvailability.UNAVAILABLE
                else -> FeatureAvailability.UNKNOWN
            }
            put(RequirementKey.TACTILE_PAVING_BRAILLE, vision)
        }

        val entranceState = reqMap[RequirementKey.STEP_FREE_ENTRY] ?: FeatureAvailability.UNKNOWN
        val liftState = reqMap[RequirementKey.ACCESSIBLE_LIFT] ?: FeatureAvailability.UNKNOWN
        val washroomState = reqMap[RequirementKey.ROLL_IN_WASHROOM] ?: FeatureAvailability.UNKNOWN

        val stages = listOf(
            JourneyStageInfo(
                stage = JourneyStageType.ENTRANCE,
                availability = entranceState,
                evidence = when (entranceState) {
                    FeatureAvailability.AVAILABLE -> "Reported available by contributor"
                    FeatureAvailability.UNAVAILABLE -> "Reported not available by contributor"
                    else -> "Unknown — awaiting confirmation"
                },
                lastUpdatedLabel = "Submitted today",
                isSampleData = false
            ),
            JourneyStageInfo(
                stage = JourneyStageType.INTERNAL_MOVEMENT,
                availability = liftState,
                evidence = when (liftState) {
                    FeatureAvailability.AVAILABLE -> "Elevator reported available"
                    FeatureAvailability.UNAVAILABLE -> "Elevator reported not available"
                    else -> "Unknown — awaiting confirmation"
                },
                lastUpdatedLabel = "Submitted today",
                isSampleData = false
            ),
            JourneyStageInfo(
                stage = JourneyStageType.WASHROOMS,
                availability = washroomState,
                evidence = when (washroomState) {
                    FeatureAvailability.AVAILABLE -> "Accessible washroom reported available"
                    FeatureAvailability.UNAVAILABLE -> "Accessible washroom reported not available"
                    else -> "Unknown — awaiting confirmation"
                },
                lastUpdatedLabel = "Submitted today",
                isSampleData = false
            )
        )

        val fullNeighborhood = listOf(payload.city, payload.state)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { city.shortName }

        val newPlace = Place(
            id = "place_" + UUID.randomUUID().toString().replace("-", "").take(12),
            name = payload.name.trim(),
            category = payload.category.trim().ifBlank { "Other" },
            address = payload.address.trim(),
            neighborhood = fullNeighborhood,
            description = payload.description.trim().ifBlank { "Community-contributed venue awaiting verification." },
            supportedTags = tags,
            amenityDetails = amenities.ifEmpty { listOf("Accessibility details not yet confirmed (all Unknown)") },
            openingHours = payload.openingHours.trim().ifBlank { "Hours not specified" },
            imageDrawableRes = 0, // No fake stock photo for user-submitted venues
            lat = payload.lat,
            lng = payload.lng,
            sensoryDetails = SensoryProfileDetails(
                noiseLevel = "Not yet rated",
                lightingCondition = "Not yet rated",
                crowdingLevel = "Not yet rated",
                quietSpaceAvailable = null,
                sensoryNotes = "Community-submitted venue; sensory details awaiting review."
            ),
            journeyStages = stages,
            supportedRequirements = reqMap,
            isSampleData = false,
            cityId = city.id,
            city = payload.city.trim(),
            state = payload.state.trim(),
            pinCode = payload.pinCode.trim(),
            contactPhone = payload.contactPhone.trim(),
            website = payload.website.trim(),
            accessibilityFeatures = states,
            potentialBarriersNote = payload.barrierNotes.trim(),
            verificationStatus = "community_reported"
        )

        placesState.value = listOf(newPlace) + placesState.value
        dao?.let { d ->
            repoScope.launch {
                d.insertUserPlace(newPlace.toUserEntity())
            }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.publishCommunityVenue(uid, newPlace)
            }
        }
        return newPlace
    }

    fun reportBarrier(
        placeId: String,
        stage: JourneyStageType,
        title: String,
        description: String,
        severity: BarrierSeverity,
        durationHours: Int = 48
    ): BarrierReport {
        val now = System.currentTimeMillis()
        val report = BarrierReport(
            id = "barrier_${UUID.randomUUID().toString().take(8)}",
            placeId = placeId,
            stage = stage,
            title = title.trim(),
            description = description.trim().ifBlank { "Reported temporary obstacle at ${stage.title}." },
            severity = severity,
            status = BarrierReportStatus.ACTIVE,
            reportedAtMillis = now,
            expiresAtMillis = now + durationHours * 3_600_000L,
            timestampLabel = "Reported just now • Active ${durationHours}h",
            confirmationsCount = 1,
            disputesCount = 0,
            isSampleData = false
        )
        barrierReportsState.value = listOf(report) + barrierReportsState.value
        invalidateAiSummary(placeId)
        persistBarrier(report)
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.publishBarrierReport(uid, report)
            }
        }
        return report
    }

    fun confirmBarrier(barrierId: String) {
        updateBarrier(barrierId) { report ->
            report.copy(
                confirmationsCount = report.confirmationsCount + 1,
                status = if (report.disputesCount > 0) BarrierReportStatus.DISPUTED else BarrierReportStatus.CONFIRMED
            )
        }
    }

    fun resolveBarrier(barrierId: String) {
        updateBarrier(barrierId) { report ->
            report.copy(status = BarrierReportStatus.RESOLVED)
        }
        if (activeUid != null && firestoreSync != null) {
            repoScope.launch {
                firestoreSync.resolveBarrierReport(barrierId)
            }
        }
    }

    fun disputeBarrier(barrierId: String) {
        updateBarrier(barrierId) { report ->
            report.copy(
                disputesCount = report.disputesCount + 1,
                status = BarrierReportStatus.DISPUTED
            )
        }
    }

    fun moderateBarrier(barrierId: String) {
        updateBarrier(barrierId) { report ->
            report.copy(status = BarrierReportStatus.MODERATED_HIDDEN)
        }
    }

    fun expireStaleBarriers(nowMillis: Long = System.currentTimeMillis()) {
        val updated = barrierReportsState.value.map { report ->
            if (report.isExpiredAt(nowMillis)) {
                val expired = report.copy(status = BarrierReportStatus.EXPIRED)
                persistBarrier(expired)
                expired
            } else {
                report
            }
        }
        barrierReportsState.value = updated
    }

    private fun updateBarrier(barrierId: String, transform: (BarrierReport) -> BarrierReport) {
        var affectedPlaceId: String? = null
        barrierReportsState.value = barrierReportsState.value.map { report ->
            if (report.id == barrierId) {
                affectedPlaceId = report.placeId
                val next = transform(report)
                persistBarrier(next)
                next
            } else {
                report
            }
        }
        affectedPlaceId?.let { invalidateAiSummary(it) }
    }

    private fun persistBarrier(report: BarrierReport) {
        dao?.let { d ->
            repoScope.launch {
                d.upsertBarrierReport(report.toEntity())
            }
        }
    }

    fun saveOrUpdateVisitPlan(
        placeId: String,
        plannedDateLabel: String,
        notes: String,
        checklist: List<VisitChecklistItem> = defaultChecklistFor(placeId)
    ) {
        val existing = visitPlansState.value[placeId]
        val plan = SavedVisitPlan(
            placeId = placeId,
            plannedDateLabel = plannedDateLabel.trim().ifBlank { "Upcoming Visit" },
            notes = notes.trim(),
            checklist = if (checklist.isEmpty()) (existing?.checklist ?: defaultChecklistFor(placeId)) else checklist,
            updatedAtMillis = System.currentTimeMillis()
        )
        visitPlansState.value = visitPlansState.value + (placeId to plan)
        dao?.let { d ->
            repoScope.launch { d.upsertVisitPlan(plan.toEntity()) }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch { firestoreSync.upsertVisitPlan(uid, plan) }
        }
    }

    fun toggleChecklistItem(placeId: String, itemId: String) {
        val current = visitPlansState.value[placeId] ?: SavedVisitPlan(
            placeId = placeId,
            plannedDateLabel = "Planned Visit",
            notes = "",
            checklist = defaultChecklistFor(placeId),
            updatedAtMillis = System.currentTimeMillis()
        )
        val updatedChecklist = current.checklist.map { item ->
            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
        }
        val nextPlan = current.copy(checklist = updatedChecklist, updatedAtMillis = System.currentTimeMillis())
        visitPlansState.value = visitPlansState.value + (placeId to nextPlan)
        dao?.let { d ->
            repoScope.launch { d.upsertVisitPlan(nextPlan.toEntity()) }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch { firestoreSync.upsertVisitPlan(uid, nextPlan) }
        }
    }

    fun addChecklistItem(placeId: String, label: String) {
        val clean = label.trim()
        if (clean.isBlank()) return
        val current = visitPlansState.value[placeId] ?: SavedVisitPlan(
            placeId = placeId,
            plannedDateLabel = "Planned Visit",
            notes = "",
            checklist = defaultChecklistFor(placeId),
            updatedAtMillis = System.currentTimeMillis()
        )
        val nextPlan = current.copy(
            checklist = current.checklist + VisitChecklistItem(
                id = "chk_${UUID.randomUUID().toString().take(8)}",
                label = clean,
                isChecked = false
            ),
            updatedAtMillis = System.currentTimeMillis()
        )
        visitPlansState.value = visitPlansState.value + (placeId to nextPlan)
        dao?.let { d ->
            repoScope.launch { d.upsertVisitPlan(nextPlan.toEntity()) }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch { firestoreSync.upsertVisitPlan(uid, nextPlan) }
        }
    }

    fun deleteVisitPlan(placeId: String) {
        visitPlansState.value = visitPlansState.value - placeId
        dao?.let { d ->
            repoScope.launch { d.deleteVisitPlan(placeId) }
        }
        val uid = activeUid
        if (uid != null && firestoreSync != null) {
            repoScope.launch { firestoreSync.deleteVisitPlan(uid, placeId) }
        }
    }

    private fun defaultChecklistFor(placeId: String): List<VisitChecklistItem> {
        val place = placesState.value.find { it.id == placeId }
        val base = mutableListOf(
            VisitChecklistItem("chk_entry", "Confirm step-free entrance location (${place?.address ?: "main entry"})"),
            VisitChecklistItem("chk_alerts", "Check active accessibility alerts on day of visit"),
            VisitChecklistItem("chk_washroom", "Locate nearest accessible washroom / changing space")
        )
        if (place?.supportedRequirements?.get(RequirementKey.HEARING_LOOP) == FeatureAvailability.AVAILABLE) {
            base.add(VisitChecklistItem("chk_audio", "Request hearing loop / caption unit at reception"))
        }
        return base
    }

    fun invalidateAiSummary(placeId: String) {
        aiSummariesState.value = aiSummariesState.value - placeId
        dao?.let { d ->
            repoScope.launch { d.deleteAiSummary(placeId) }
        }
    }

    fun invalidateAllAiSummaries() {
        aiSummariesState.value = emptyMap()
        dao?.let { d ->
            repoScope.launch { d.clearAllAiSummaries() }
        }
    }

    suspend fun generateOrGetAiSummary(
        placeId: String,
        passportProfile: PassportProfile = DefaultPassports.initialPassport.activeProfile,
        forceRefresh: Boolean = false
    ): AiSummary {
        val place = placesState.value.find { it.id == placeId }
            ?: throw IllegalArgumentException("Place not found: $placeId")
        val reviews = reviewsState.value.filter { it.placeId == placeId }
        val barriers = barrierReportsState.value.filter { it.placeId == placeId }

        val cached = aiSummariesState.value[placeId]
        if (!forceRefresh &&
            cached != null &&
            cached.profileContextId == passportProfile.id &&
            cached.reviewCountAnalyzed == reviews.size
        ) {
            return cached
        }

        val stats = computeStats(
            place = place,
            reviews = reviews,
            barriers = barriers,
            visitPlan = visitPlansState.value[placeId],
            aiSummary = null,
            passportProfile = passportProfile
        )

        val summary = geminiService.generateCommunitySummary(stats, passportProfile)
        aiSummariesState.value = aiSummariesState.value + (placeId to summary)
        dao?.upsertAiSummary(summary.toEntity())
        return summary
    }

    suspend fun askAccessibilityAssistant(
        query: String,
        cityPlaces: List<PlaceWithStats>,
        activeProfile: PassportProfile,
        cityName: String
    ): AskAccessPathResult {
        return geminiService.answerAccessibilityQuery(
            query = query,
            places = cityPlaces,
            activeProfile = activeProfile,
            cityName = cityName
        )
    }

    private fun computeStats(
        place: Place,
        reviews: List<Review>,
        barriers: List<BarrierReport>,
        visitPlan: SavedVisitPlan?,
        aiSummary: AiSummary?,
        passportProfile: PassportProfile
    ): PlaceWithStats {
        val stepFreeAvg = if (reviews.isEmpty()) 4.0f else reviews.map { it.stepFreeRating }.average().toFloat()
        val liftsAvg = if (reviews.isEmpty()) 4.0f else reviews.map { it.liftsRating }.average().toFloat()
        val washroomsAvg = if (reviews.isEmpty()) 4.0f else reviews.map { it.washroomsRating }.average().toFloat()
        val seatingAvg = if (reviews.isEmpty()) 4.0f else reviews.map { it.seatingRating }.average().toFloat()
        val wayfindingAvg = if (reviews.isEmpty()) 4.0f else reviews.map { it.wayfindingRating }.average().toFloat()
        val overallAvg = (stepFreeAvg + liftsAvg + washroomsAvg + seatingAvg + wayfindingAvg) / 5.0f

        val assessment = CanIVisitEngine.evaluate(
            place = place,
            reviews = reviews,
            barrierReports = barriers,
            passportProfile = passportProfile
        )

        val validCachedSummary = aiSummary?.takeIf {
            it.profileContextId == passportProfile.id && it.reviewCountAnalyzed == reviews.size
        }

        return PlaceWithStats(
            place = place,
            reviews = reviews,
            overallScore = overallAvg,
            stepFreeScore = stepFreeAvg,
            liftsScore = liftsAvg,
            washroomsScore = washroomsAvg,
            seatingScore = seatingAvg,
            wayfindingScore = wayfindingAvg,
            reviewCount = reviews.size,
            aiSummary = validCachedSummary,
            barrierReports = barriers,
            canIVisit = assessment,
            confidenceLevel = assessment.confidenceLevel,
            visitPlan = visitPlan
        )
    }
}

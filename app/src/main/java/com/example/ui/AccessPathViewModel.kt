package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AccessPathRepository
import com.example.data.AskAccessPathResult
import com.example.data.GeminiAiService
import com.example.data.UserProfileRepository
import com.example.data.local.AccessPathDatabase
import com.example.data.remote.FirebaseStoragePhotoRepository
import com.example.data.remote.FirestoreSyncRepository
import com.example.model.AddVenueFormPayload
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityPassport
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.BarrierSeverity
import com.example.model.JourneyStageType
import com.example.model.PassportProfile
import com.example.model.PendingPhotoUpload
import com.example.model.PhotoUploadStatus
import com.example.model.PlaceWithStats
import com.example.model.PrivacyPreferences
import com.example.model.RequirementKey
import com.example.model.SuitabilityStatus
import com.example.model.SupportedCities
import com.example.model.UserProfile
import com.example.model.VenueCategoryFilter
import com.example.model.VenuePhoto
import com.example.model.VisitChecklistItem
import com.example.security.SecureVault
import com.example.ui.auth.AuthEntryDestination
import com.example.ui.auth.AuthRepository
import com.example.ui.auth.AuthSessionState
import com.example.ui.auth.StartupAuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class PrimaryTab(val route: String, val label: String) {
    HOME("home", "Home"),
    EXPLORE("explore", "Explore"),
    MAP("map", "Navigate"),
    SAVED("saved", "Saved"),
    PROFILE("profile", "Profile")
}

enum class SortOption(val label: String) {
    RECOMMENDED("Recommended"),
    HIGHEST_RATED("Highest Rated"),
    MOST_REVIEWED("Most Reviewed"),
    NAME_AZ("Name (A–Z)")
}

data class RecentlyViewedEntry(
    val placeId: String,
    val viewedAtMillis: Long
)

data class RecentlyViewedPlace(
    val placeStats: PlaceWithStats,
    val viewedAtMillis: Long
)

data class RemovedBookmarkUndo(
    val placeId: String,
    val placeName: String
)

private const val MAX_RECENTLY_VIEWED_ENTRIES = 30

class AccessPathViewModel(
    private val repository: AccessPathRepository = AccessPathRepository(),
    private val profileRepository: UserProfileRepository = UserProfileRepository(),
    private val secureVault: SecureVault? = null,
    private val authRepository: AuthRepository? = null,
    private val photoRepository: FirebaseStoragePhotoRepository? = null
) : ViewModel() {

    private val _selectedCity = MutableStateFlow(
        SupportedCities.byId(
            secureVault?.getString(SecureVault.KEY_SELECTED_CITY, SupportedCities.SAN_FRANCISCO.id)
        )
    )
    val selectedCity: StateFlow<AppCity> = _selectedCity.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _recentSearches = MutableStateFlow(loadRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _selectedVenueCategory = MutableStateFlow(VenueCategoryFilter.ALL)
    val selectedVenueCategory: StateFlow<VenueCategoryFilter> = _selectedVenueCategory.asStateFlow()

    private val _selectedCategories = MutableStateFlow<Set<AccessibilityCategory>>(emptySet())
    val selectedCategories: StateFlow<Set<AccessibilityCategory>> = _selectedCategories.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.RECOMMENDED)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _onlySuitableFilter = MutableStateFlow(false)
    val onlySuitableFilter: StateFlow<Boolean> = _onlySuitableFilter.asStateFlow()

    private val _onlyParkingFilter = MutableStateFlow(false)
    val onlyParkingFilter: StateFlow<Boolean> = _onlyParkingFilter.asStateFlow()

    private val _userCoordinates = MutableStateFlow<Pair<Double, Double>?>(null)
    val userCoordinates: StateFlow<Pair<Double, Double>?> = _userCoordinates.asStateFlow()

    // Map camera & selection state preserved across tabs and detail navigation
    private val _mapSelectedPlaceId = MutableStateFlow<String?>(null)
    val mapSelectedPlaceId: StateFlow<String?> = _mapSelectedPlaceId.asStateFlow()

    private val _mapZoom = MutableStateFlow(1.0f)
    val mapZoom: StateFlow<Float> = _mapZoom.asStateFlow()

    private val _mapPanX = MutableStateFlow(0f)
    val mapPanX: StateFlow<Float> = _mapPanX.asStateFlow()

    private val _mapPanY = MutableStateFlow(0f)
    val mapPanY: StateFlow<Float> = _mapPanY.asStateFlow()

    private val _isMapFullscreen = MutableStateFlow(false)
    val isMapFullscreen: StateFlow<Boolean> = _isMapFullscreen.asStateFlow()

    // Home scroll state preservation
    private val _exploreFirstVisibleIndex = MutableStateFlow(0)
    val exploreFirstVisibleIndex: StateFlow<Int> = _exploreFirstVisibleIndex.asStateFlow()

    // Account-scoped persistent recently viewed venues (no precise coordinates stored)
    private var activeHistoryAccountUid: String? = null
    private val _recentlyViewedEntries = MutableStateFlow<List<RecentlyViewedEntry>>(
        loadRecentlyViewedEntries(null)
    )
    val recentlyViewedEntries: StateFlow<List<RecentlyViewedEntry>> = _recentlyViewedEntries.asStateFlow()

    val recentlyViewedPlaceIds: StateFlow<List<String>> = _recentlyViewedEntries
        .map { entries -> entries.map { it.placeId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _recentlyViewedEntries.value.map { it.placeId })

    private val _lastRemovedBookmark = MutableStateFlow<RemovedBookmarkUndo?>(null)
    val lastRemovedBookmark: StateFlow<RemovedBookmarkUndo?> = _lastRemovedBookmark.asStateFlow()

    // AI Summary state & active request cancellation
    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _aiErrorMessage = MutableStateFlow<String?>(null)
    val aiErrorMessage: StateFlow<String?> = _aiErrorMessage.asStateFlow()

    private var aiSummaryJob: Job? = null

    // Ask AccessPath assistant state
    private val _askQueryResult = MutableStateFlow<AskAccessPathResult?>(null)
    val askQueryResult: StateFlow<AskAccessPathResult?> = _askQueryResult.asStateFlow()

    private val _isAskLoading = MutableStateFlow(false)
    val isAskLoading: StateFlow<Boolean> = _isAskLoading.asStateFlow()

    // Duplicate-submission guards
    private val _isSubmittingPlace = MutableStateFlow(false)
    val isSubmittingPlace: StateFlow<Boolean> = _isSubmittingPlace.asStateFlow()

    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()

    private val _isSubmittingBarrier = MutableStateFlow(false)
    val isSubmittingBarrier: StateFlow<Boolean> = _isSubmittingBarrier.asStateFlow()

    // Saved venues comparison list (max 3 venues)
    private val _comparedPlaceIds = MutableStateFlow<List<String>>(emptyList())
    val comparedPlaceIds: StateFlow<List<String>> = _comparedPlaceIds.asStateFlow()

    private val _transientNotice = MutableStateFlow<String?>(null)
    val transientNotice: StateFlow<String?> = _transientNotice.asStateFlow()

    // Venue photos state (cloud-synced from Firestore + Firebase Storage)
    private val _venuePhotosByPlaceId = MutableStateFlow<Map<String, List<VenuePhoto>>>(emptyMap())
    val venuePhotosByPlaceId: StateFlow<Map<String, List<VenuePhoto>>> = _venuePhotosByPlaceId.asStateFlow()

    private val _addPhotosDrafts = MutableStateFlow<List<PendingPhotoUpload>>(emptyList())
    val addPhotosDrafts: StateFlow<List<PendingPhotoUpload>> = _addPhotosDrafts.asStateFlow()

    private val _isUploadingPhotos = MutableStateFlow(false)
    val isUploadingPhotos: StateFlow<Boolean> = _isUploadingPhotos.asStateFlow()

    private val _photoUploadMessage = MutableStateFlow<String?>(null)
    val photoUploadMessage: StateFlow<String?> = _photoUploadMessage.asStateFlow()

    private val venuePhotoListeners = mutableMapOf<String, Job>()
    private var recentPhotosJob: Job? = null

    // Auth flows (fallback gracefully to guest/main when authRepository is null in isolated unit tests)
    val authSession: StateFlow<AuthSessionState> = authRepository?.sessionState
        ?: MutableStateFlow(AuthSessionState.Guest)

    val entryDestination: StateFlow<AuthEntryDestination> = authRepository?.entryDestination
        ?: MutableStateFlow(AuthEntryDestination.MAIN_APP)

    val isAuthBusy: StateFlow<Boolean> = authRepository?.isBusy
        ?: MutableStateFlow(false)

    val authMessage: StateFlow<String?> = authRepository?.authMessage
        ?: MutableStateFlow(null)

    val startupAuthState: StateFlow<StartupAuthState> = authRepository?.startupState
        ?: MutableStateFlow(StartupAuthState.Ready(isAuthenticated = false))

    val isFirebaseAuthAvailable: Boolean
        get() = authRepository?.isFirebaseAuthAvailable ?: false

    val isGoogleSignInAvailable: Boolean
        get() = authRepository?.isGoogleSignInAvailable ?: false

    val isEmailPasswordProviderDisabled: StateFlow<Boolean> =
        authRepository?.isEmailPasswordProviderDisabled ?: MutableStateFlow(false)

    val firebaseProjectId: String?
        get() = authRepository?.firebaseProjectId

    val firebaseConfigError: String?
        get() = authRepository?.firebaseConfigError

    // Accessibility Passport & User Profile
    val accessibilityPassport: StateFlow<AccessibilityPassport> = profileRepository.accessibilityPassport
    val userProfile: StateFlow<UserProfile> = profileRepository.userProfile

    val activePassportProfile: StateFlow<PassportProfile> = accessibilityPassport
        .map { it.effectiveProfile() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, accessibilityPassport.value.effectiveProfile())

    val selectedProfile: StateFlow<AccessibilityProfile> = activePassportProfile
        .map { it.baseProfile }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccessibilityProfile.WHEELCHAIR)

    val allPlaces: StateFlow<List<PlaceWithStats>> = repository
        .observeAllPlacesWithStats(activePassportProfile)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cityPlaces: StateFlow<List<PlaceWithStats>> = combine(
        allPlaces,
        _selectedCity
    ) { places, city ->
        places.filter { it.place.cityId == city.id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filteredPlaces: StateFlow<List<PlaceWithStats>> = combine(
        cityPlaces,
        _searchQuery,
        _selectedCategories,
        _selectedVenueCategory,
        _sortOption,
        _onlySuitableFilter,
        _onlyParkingFilter,
        selectedProfile
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val places = values[0] as List<PlaceWithStats>
        val query = values[1] as String
        @Suppress("UNCHECKED_CAST")
        val tags = values[2] as Set<AccessibilityCategory>
        val venueCategory = values[3] as VenueCategoryFilter
        val sort = values[4] as SortOption
        val onlySuitable = values[5] as Boolean
        val onlyParking = values[6] as Boolean
        val profile = values[7] as AccessibilityProfile

        val filtered = places.filter { item ->
            val place = item.place
            val matchesQuery = query.isBlank() ||
                place.name.contains(query, ignoreCase = true) ||
                place.category.contains(query, ignoreCase = true) ||
                place.address.contains(query, ignoreCase = true) ||
                place.neighborhood.contains(query, ignoreCase = true) ||
                place.amenityDetails.any { it.contains(query, ignoreCase = true) }

            val matchesTags = tags.isEmpty() || tags.all { requiredTag ->
                place.supportedTags.contains(requiredTag)
            }

            val matchesVenueCategory = venueCategory.matchesPlace(place)

            val matchesSuitability = !onlySuitable ||
                item.canIVisit?.status == SuitabilityStatus.SUITABLE

            val matchesParking = !onlyParking ||
                place.amenityDetails.any { it.contains("parking", ignoreCase = true) } ||
                place.description.contains("parking", ignoreCase = true)

            matchesQuery && matchesTags && matchesVenueCategory && matchesSuitability && matchesParking
        }

        when (sort) {
            SortOption.RECOMMENDED -> filtered.sortedByDescending { item ->
                val suitBonus = when (item.canIVisit?.status) {
                    SuitabilityStatus.SUITABLE -> 2.0f
                    SuitabilityStatus.PARTIALLY_SUITABLE -> 0.5f
                    SuitabilityStatus.INSUFFICIENT_INFO -> 0f
                    SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS -> -3.0f
                    null -> 0f
                }
                item.personalizedScore(profile) + suitBonus
            }
            SortOption.HIGHEST_RATED -> filtered.sortedByDescending { it.personalizedScore(profile) }
            SortOption.MOST_REVIEWED -> filtered.sortedByDescending { it.reviewCount }
            SortOption.NAME_AZ -> filtered.sortedBy { it.place.name }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedPlaces: StateFlow<List<PlaceWithStats>> = allPlaces
        .map { list -> list.filter { it.place.isBookmarked || it.visitPlan != null } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val comparedPlaces: StateFlow<List<PlaceWithStats>> = combine(
        allPlaces,
        _comparedPlaceIds
    ) { places, ids ->
        ids.mapNotNull { id -> places.find { it.place.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentlyViewedHistory: StateFlow<List<RecentlyViewedPlace>> = combine(
        allPlaces,
        _recentlyViewedEntries
    ) { places, entries ->
        entries
            .sortedByDescending { it.viewedAtMillis }
            .mapNotNull { entry ->
                places.find { it.place.id == entry.placeId }?.let { stats ->
                    RecentlyViewedPlace(placeStats = stats, viewedAtMillis = entry.viewedAtMillis)
                }
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentlyViewedPlaces: StateFlow<List<PlaceWithStats>> = recentlyViewedHistory
        .map { history -> history.map { it.placeStats } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            allPlaces.collect { list ->
                profileRepository.updateSavedPlacesCount(list.count { it.place.isBookmarked })
            }
        }
        if (authRepository != null) {
            viewModelScope.launch {
                authRepository.sessionState.collect { session ->
                    when (session) {
                        is AuthSessionState.Authenticated -> {
                            switchHistoryAccount(session.uid)
                            repository.bindAuthenticatedUser(session.uid)
                            profileRepository.bindAuthenticatedUser(
                                uid = session.uid,
                                displayName = session.displayName,
                                email = session.email,
                                isVerified = session.isEmailVerified
                            )
                            authRepository.retryPendingProfileSync()
                            startRecentPhotosListener()
                        }
                        AuthSessionState.Guest -> {
                            switchHistoryAccount(null)
                            repository.bindAuthenticatedUser(null)
                            profileRepository.bindAuthenticatedUser(null, null, null, false)
                            recentPhotosJob?.cancel()
                        }
                    }
                }
            }
            viewModelScope.launch {
                authRepository.pendingProfileSyncNotice.collect { notice ->
                    if (!notice.isNullOrBlank()) {
                        _transientNotice.value = notice
                    }
                }
            }
        }
        repository.expireStaleBarriers()
    }

    override fun onCleared() {
        super.onCleared()
        recentPhotosJob?.cancel()
        venuePhotoListeners.values.forEach { it.cancel() }
        venuePhotoListeners.clear()
        authRepository?.cleanup()
    }

    fun selectCity(cityId: String) {
        val nextCity = SupportedCities.byId(cityId)
        if (_selectedCity.value.id == nextCity.id) return
        _selectedCity.value = nextCity
        secureVault?.putString(SecureVault.KEY_SELECTED_CITY, nextCity.id)
        _mapSelectedPlaceId.value = null
        _mapZoom.value = 1.0f
        _mapPanX.value = 0f
        _mapPanY.value = 0f
        _exploreFirstVisibleIndex.value = 0
        _askQueryResult.value = null
    }

    fun updateUserCoordinates(lat: Double, lng: Double) {
        if (lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0) {
            _userCoordinates.value = lat to lng
        }
    }

    fun distanceLabel(placeStats: PlaceWithStats): String? {
        val p = placeStats.place
        val coords = _userCoordinates.value
        val minimize = accessibilityPassport.value.privacy.minimizeLocationCollection
        val (refLat, refLng) = if (coords != null && !minimize) {
            coords
        } else {
            val city = SupportedCities.byId(p.cityId)
            city.centerLat to city.centerLng
        }
        val km = SupportedCities.haversineKm(refLat, refLng, p.lat, p.lng)
        return SupportedCities.formatDistance(km)
    }

    fun markPlaceViewed(placeId: String, timestampMillis: Long = System.currentTimeMillis()) {
        if (placeId.isBlank()) return
        val updated = (
            listOf(RecentlyViewedEntry(placeId = placeId, viewedAtMillis = timestampMillis)) +
                _recentlyViewedEntries.value.filterNot { it.placeId == placeId }
            ).take(MAX_RECENTLY_VIEWED_ENTRIES)
        _recentlyViewedEntries.value = updated
        persistRecentlyViewedEntries(activeHistoryAccountUid, updated)
    }

    fun removeRecentlyViewed(placeId: String) {
        val updated = _recentlyViewedEntries.value.filterNot { it.placeId == placeId }
        _recentlyViewedEntries.value = updated
        persistRecentlyViewedEntries(activeHistoryAccountUid, updated)
    }

    fun clearRecentlyViewed() {
        _recentlyViewedEntries.value = emptyList()
        persistRecentlyViewedEntries(activeHistoryAccountUid, emptyList())
    }

    fun switchHistoryAccount(uid: String?) {
        activeHistoryAccountUid = uid
        _recentlyViewedEntries.value = loadRecentlyViewedEntries(uid)
    }

    private fun loadRecentlyViewedEntries(uid: String?): List<RecentlyViewedEntry> {
        val vault = secureVault ?: return emptyList()
        val raw = vault.getString(SecureVault.recentlyViewedKeyFor(uid), "")
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList<RecentlyViewedEntry> {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("placeId").trim()
                    val ts = obj.optLong("viewedAtMillis", 0L)
                    if (id.isNotEmpty() && ts > 0L && none { entry -> entry.placeId == id }) {
                        add(RecentlyViewedEntry(placeId = id, viewedAtMillis = ts))
                    }
                }
            }.sortedByDescending { it.viewedAtMillis }.take(MAX_RECENTLY_VIEWED_ENTRIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistRecentlyViewedEntries(uid: String?, entries: List<RecentlyViewedEntry>) {
        val vault = secureVault ?: return
        val key = SecureVault.recentlyViewedKeyFor(uid)
        if (entries.isEmpty()) {
            vault.remove(key)
            return
        }
        val arr = JSONArray()
        entries.take(MAX_RECENTLY_VIEWED_ENTRIES).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("placeId", entry.placeId)
                    put("viewedAtMillis", entry.viewedAtMillis)
                }
            )
        }
        vault.putString(key, arr.toString())
    }

    fun observePlaceDetail(placeId: String): StateFlow<PlaceWithStats?> {
        return allPlaces.map { list -> list.find { it.place.id == placeId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun recordRecentSearch(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.length < 2) return
        val next = (listOf(clean) + _recentSearches.value.filterNot {
            it.equals(clean, ignoreCase = true)
        }).take(6)
        _recentSearches.value = next
        persistRecentSearches(next)
    }

    fun removeRecentSearch(query: String) {
        val next = _recentSearches.value.filterNot { it == query }
        _recentSearches.value = next
        persistRecentSearches(next)
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        persistRecentSearches(emptyList())
    }

    private fun loadRecentSearches(): List<String> {
        val raw = secureVault?.getString(SecureVault.KEY_RECENT_SEARCHES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistRecentSearches(items: List<String>) {
        val arr = JSONArray().apply { items.forEach { put(it) } }
        secureVault?.putString(SecureVault.KEY_RECENT_SEARCHES, arr.toString())
    }

    fun setVenueCategory(filter: VenueCategoryFilter) {
        _selectedVenueCategory.value = filter
    }

    fun toggleCategory(category: AccessibilityCategory) {
        val current = _selectedCategories.value
        _selectedCategories.value = if (current.contains(category)) current - category else current + category
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun setOnlySuitableFilter(enabled: Boolean) {
        _onlySuitableFilter.value = enabled
    }

    fun setOnlyParkingFilter(enabled: Boolean) {
        _onlyParkingFilter.value = enabled
    }

    fun clearFilters() {
        _selectedCategories.value = emptySet()
        _selectedVenueCategory.value = VenueCategoryFilter.ALL
        _onlySuitableFilter.value = false
        _onlyParkingFilter.value = false
    }

    fun updateExploreScrollIndex(index: Int) {
        _exploreFirstVisibleIndex.value = index
    }

    fun toggleBookmark(placeId: String) {
        val targetPlace = allPlaces.value.find { it.place.id == placeId }?.place
        val wasBookmarked = targetPlace?.isBookmarked ?: false
        val newState = !wasBookmarked

        if (!newState && targetPlace != null) {
            _lastRemovedBookmark.value = RemovedBookmarkUndo(placeId, targetPlace.name)
            _transientNotice.value = null
        } else if (newState && _lastRemovedBookmark.value?.placeId == placeId) {
            _lastRemovedBookmark.value = null
        }

        repository.setBookmark(
            placeId = placeId,
            bookmarked = newState,
            onFailure = { errorMessage ->
                _lastRemovedBookmark.value = null
                _transientNotice.value = errorMessage
            }
        )
    }

    fun undoRemoveBookmark() {
        val removed = _lastRemovedBookmark.value ?: return
        _lastRemovedBookmark.value = null
        repository.setBookmark(
            placeId = removed.placeId,
            bookmarked = true,
            onFailure = { errorMessage ->
                _transientNotice.value = errorMessage
            }
        )
    }

    fun dismissRemovedBookmarkUndo() {
        _lastRemovedBookmark.value = null
    }

    fun toggleComparePlace(placeId: String) {
        val current = _comparedPlaceIds.value
        if (current.contains(placeId)) {
            _comparedPlaceIds.value = current - placeId
        } else if (current.size >= 3) {
            _transientNotice.value = "You can compare up to 3 venues at a time. Remove one first."
        } else {
            _comparedPlaceIds.value = current + placeId
        }
    }

    fun removeComparePlace(placeId: String) {
        _comparedPlaceIds.value = _comparedPlaceIds.value - placeId
    }

    fun clearComparePlaces() {
        _comparedPlaceIds.value = emptyList()
    }

    fun clearTransientNotice() {
        _transientNotice.value = null
    }

    fun toggleHelpfulReview(reviewId: String) {
        repository.toggleHelpfulReview(reviewId)
    }

    fun selectMapPlace(placeId: String?) {
        _mapSelectedPlaceId.value = placeId
    }

    fun updateMapCamera(zoom: Float, panX: Float, panY: Float) {
        _mapZoom.value = zoom.coerceIn(1.0f, 3.6f)
        _mapPanX.value = panX
        _mapPanY.value = panY
    }

    fun setMapFullscreen(fullscreen: Boolean) {
        _isMapFullscreen.value = fullscreen
    }

    fun focusPlaceOnMap(placeId: String) {
        allPlaces.value.find { it.place.id == placeId }?.let { target ->
            if (_selectedCity.value.id != target.place.cityId) {
                _selectedCity.value = SupportedCities.byId(target.place.cityId)
            }
        }
        _mapSelectedPlaceId.value = placeId
        _mapZoom.value = 1.85f
        _mapPanX.value = 0f
        _mapPanY.value = 0f
    }

    fun setSelectedProfile(profile: AccessibilityProfile) {
        profileRepository.selectBaseAccessibilityProfile(profile)
        repository.invalidateAllAiSummaries()
    }

    fun selectPassportProfile(profileId: String) {
        profileRepository.selectPassportProfile(profileId)
        repository.invalidateAllAiSummaries()
    }

    fun setFamilyMode(enabled: Boolean, companionIds: Set<String>) {
        profileRepository.setFamilyMode(enabled, companionIds)
        repository.invalidateAllAiSummaries()
        _transientNotice.value = if (enabled) {
            "Family Mode updated across selected companion profiles."
        } else {
            "Switched back to single primary profile."
        }
    }

    fun createPassportProfile(
        name: String,
        baseProfile: AccessibilityProfile,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) {
        profileRepository.createPassportProfile(
            name = name,
            baseProfile = baseProfile,
            essentialRequirements = essentialRequirements,
            preferredRequirements = preferredRequirements
        )
        repository.invalidateAllAiSummaries()
        _transientNotice.value = "Accessibility preferences profile saved."
    }

    fun updatePassportRequirements(
        profileId: String,
        essentialRequirements: Set<RequirementKey>,
        preferredRequirements: Set<RequirementKey>
    ) {
        profileRepository.updatePassportRequirements(profileId, essentialRequirements, preferredRequirements)
        repository.invalidateAllAiSummaries()
    }

    fun updatePrivacyPreferences(privacy: PrivacyPreferences) {
        profileRepository.updatePrivacyPreferences(privacy)
        _transientNotice.value = "Privacy settings updated."
    }

    fun submitAskQuery(query: String) {
        if (_isAskLoading.value) return
        viewModelScope.launch {
            _isAskLoading.value = true
            try {
                _askQueryResult.value = repository.askAccessibilityAssistant(
                    query = query,
                    cityPlaces = cityPlaces.value,
                    activeProfile = activePassportProfile.value,
                    cityName = _selectedCity.value.displayName
                )
            } finally {
                _isAskLoading.value = false
            }
        }
    }

    fun clearAskResult() {
        _askQueryResult.value = null
    }

    fun generateAiSummary(placeId: String, forceRefresh: Boolean = false) {
        aiSummaryJob?.cancel()
        aiSummaryJob = viewModelScope.launch {
            _isAiLoading.value = true
            _aiErrorMessage.value = null
            try {
                repository.generateOrGetAiSummary(
                    placeId = placeId,
                    passportProfile = activePassportProfile.value,
                    forceRefresh = forceRefresh
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _aiErrorMessage.value =
                    "Summary generation could not be completed (${e.javaClass.simpleName}). You can retry or rely on verified venue stage data."
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun clearAiError() {
        _aiErrorMessage.value = null
    }

    fun submitQuickStepCheck(placeId: String, hasStepsAtEntrance: Boolean?) {
        repository.submitQuickStepCheck(placeId, hasStepsAtEntrance)
        _transientNotice.value = when (hasStepsAtEntrance) {
            false -> "Thanks! Confirmed step-free entrance check."
            true -> "Thanks! Entrance steps noted for other visitors."
            null -> "Entrance check saved as unsure."
        }
    }

    fun submitReview(
        placeId: String,
        authorName: String,
        authorRole: String,
        stepFreeRating: Int,
        liftsRating: Int,
        washroomsRating: Int,
        seatingRating: Int,
        wayfindingRating: Int,
        comment: String
    ) {
        if (_isSubmittingReview.value) return
        viewModelScope.launch {
            _isSubmittingReview.value = true
            try {
                val safeName = if (accessibilityPassport.value.privacy.shareProfileInReviews) {
                    authorName
                } else {
                    "Community Visitor"
                }
                repository.addReview(
                    placeId = placeId,
                    authorName = safeName,
                    authorRole = authorRole,
                    stepFreeRating = stepFreeRating,
                    liftsRating = liftsRating,
                    washroomsRating = washroomsRating,
                    seatingRating = seatingRating,
                    wayfindingRating = wayfindingRating,
                    comment = comment
                )
                profileRepository.incrementReviewCount()
                _transientNotice.value = "Review published and scores updated."
            } finally {
                _isSubmittingReview.value = false
            }
        }
    }

    fun addPlace(
        name: String,
        category: String,
        address: String,
        neighborhood: String,
        description: String,
        tags: Set<AccessibilityCategory>,
        amenities: List<String>,
        hours: String,
        onCreated: (String) -> Unit = {}
    ) {
        if (_isSubmittingPlace.value) return
        viewModelScope.launch {
            _isSubmittingPlace.value = true
            try {
                val newPlace = repository.addNewPlace(
                    name = name,
                    category = category,
                    address = address,
                    neighborhood = neighborhood,
                    description = description,
                    tags = tags,
                    amenities = amenities,
                    hours = hours,
                    cityId = _selectedCity.value.id
                )
                onCreated(newPlace.id)
            } finally {
                _isSubmittingPlace.value = false
            }
        }
    }

    fun addPlaceFromForm(
        payload: AddVenueFormPayload,
        onCreated: (String) -> Unit = {}
    ) {
        if (_isSubmittingPlace.value) return
        viewModelScope.launch {
            _isSubmittingPlace.value = true
            try {
                val newPlace = repository.addNewPlaceFromForm(
                    payload = payload,
                    cityId = _selectedCity.value.id
                )
                if (payload.pendingPhotos.isNotEmpty()) {
                    _addPhotosDrafts.value = payload.pendingPhotos
                    val uploadSummary = uploadPhotoBatchInternal(
                        venueId = newPlace.id,
                        drafts = payload.pendingPhotos,
                        startingOrder = 0
                    )
                    _transientNotice.value = uploadSummary
                } else {
                    _transientNotice.value = "Venue added to AccessPath."
                }
                onCreated(newPlace.id)
            } finally {
                _isSubmittingPlace.value = false
            }
        }
    }

    private fun startRecentPhotosListener() {
        val repo = photoRepository ?: return
        recentPhotosJob?.cancel()
        recentPhotosJob = viewModelScope.launch {
            repo.observeRecentCommunityPhotos().collect { grouped ->
                _venuePhotosByPlaceId.value = _venuePhotosByPlaceId.value.toMutableMap().apply {
                    grouped.forEach { (venueId, list) -> put(venueId, list) }
                }
            }
        }
    }

    fun ensureVenuePhotosObserved(venueId: String) {
        val repo = photoRepository ?: return
        if (venuePhotoListeners.containsKey(venueId)) return
        venuePhotoListeners[venueId] = viewModelScope.launch {
            repo.observeVenuePhotos(venueId).collect { list ->
                if (list.isNotEmpty()) {
                    _venuePhotosByPlaceId.value = _venuePhotosByPlaceId.value.toMutableMap().apply {
                        put(venueId, list)
                    }
                }
            }
        }
    }

    fun updateAddPhotosDrafts(drafts: List<PendingPhotoUpload>) {
        _addPhotosDrafts.value = drafts
        _photoUploadMessage.value = null
    }

    fun clearAddPhotosDrafts() {
        _addPhotosDrafts.value = emptyList()
        _photoUploadMessage.value = null
    }

    fun uploadPendingPhotosForVenue(venueId: String) {
        if (_isUploadingPhotos.value) return
        val current = _addPhotosDrafts.value
        if (current.isEmpty()) return
        val existingCount = _venuePhotosByPlaceId.value[venueId]?.size ?: 0
        viewModelScope.launch {
            val summary = uploadPhotoBatchInternal(venueId, current, existingCount)
            _photoUploadMessage.value = summary
            _transientNotice.value = summary
        }
    }

    fun retrySinglePhotoUpload(venueId: String, localId: String) {
        val target = _addPhotosDrafts.value.find { it.localId == localId } ?: return
        val existingCount = _venuePhotosByPlaceId.value[venueId]?.size ?: 0
        viewModelScope.launch {
            uploadPhotoBatchInternal(venueId, listOf(target), existingCount)
        }
    }

    fun cancelSinglePhotoUpload(localId: String) {
        photoRepository?.cancelUpload(localId)
        _addPhotosDrafts.value = _addPhotosDrafts.value.map { draft ->
            if (draft.localId == localId &&
                (draft.status == PhotoUploadStatus.UPLOADING || draft.status == PhotoUploadStatus.VALIDATING)
            ) {
                draft.copy(status = PhotoUploadStatus.CANCELLED, errorMessage = "Upload cancelled.")
            } else draft
        }
    }

    private suspend fun uploadPhotoBatchInternal(
        venueId: String,
        drafts: List<PendingPhotoUpload>,
        startingOrder: Int
    ): String {
        val repo = photoRepository
            ?: return "Firebase Storage is not initialized in this environment."
        val session = authSession.value as? AuthSessionState.Authenticated
            ?: return "Please sign in before uploading venue photos."

        val existingHashes = _venuePhotosByPlaceId.value[venueId]
            ?.map { it.contentHash }
            ?.filter { it.isNotBlank() }
            ?.toMutableSet() ?: mutableSetOf()

        _isUploadingPhotos.value = true
        var uploadedCount = 0
        var failedCount = 0
        try {
            drafts.forEachIndexed { idx, draft ->
                if (draft.status == PhotoUploadStatus.UPLOADED) return@forEachIndexed
                updateDraft(draft.localId) {
                    it.copy(status = PhotoUploadStatus.VALIDATING, progress = 0.05f, errorMessage = null)
                }
                val result = repo.uploadVenuePhoto(
                    draftId = draft.localId,
                    venueId = venueId,
                    uri = draft.uri,
                    category = draft.category,
                    description = draft.description,
                    uploaderUid = session.uid,
                    uploaderName = session.displayName.ifBlank { "Community Contributor" },
                    displayOrder = startingOrder + idx,
                    isCover = draft.isCover && startingOrder == 0,
                    existingHashes = existingHashes,
                    onProgress = { pct ->
                        val st = when {
                            pct >= 0.90f -> PhotoUploadStatus.SAVING_METADATA
                            pct >= 0.10f -> PhotoUploadStatus.UPLOADING
                            else -> PhotoUploadStatus.VALIDATING
                        }
                        updateDraft(draft.localId) { it.copy(status = st, progress = pct) }
                    }
                )
                result.fold(
                    onSuccess = { uploaded ->
                        uploadedCount += 1
                        if (uploaded.contentHash.isNotBlank()) existingHashes.add(uploaded.contentHash)
                        updateDraft(draft.localId) {
                            it.copy(
                                status = PhotoUploadStatus.UPLOADED,
                                progress = 1f,
                                uploadedPhoto = uploaded,
                                errorMessage = null
                            )
                        }
                        val currentList = _venuePhotosByPlaceId.value[venueId].orEmpty()
                        _venuePhotosByPlaceId.value = _venuePhotosByPlaceId.value.toMutableMap().apply {
                            put(venueId, (currentList + uploaded).distinctBy { p -> p.id })
                        }
                    },
                    onFailure = { err ->
                        failedCount += 1
                        val cancelled = err.message?.contains("cancel", ignoreCase = true) == true
                        updateDraft(draft.localId) {
                            it.copy(
                                status = if (cancelled) PhotoUploadStatus.CANCELLED else PhotoUploadStatus.FAILED,
                                errorMessage = err.message ?: "Upload failed."
                            )
                        }
                    }
                )
            }
        } finally {
            _isUploadingPhotos.value = false
        }

        return when {
            uploadedCount > 0 && failedCount == 0 ->
                "Uploaded $uploadedCount photo${if (uploadedCount == 1) "" else "s"} successfully."
            uploadedCount > 0 && failedCount > 0 ->
                "Uploaded $uploadedCount photo(s); $failedCount failed. Tap Retry on failed items."
            else ->
                "Photo upload failed ($failedCount item${if (failedCount == 1) "" else "s"}). Check Firebase Storage setup or retry."
        }
    }

    private fun updateDraft(localId: String, transform: (PendingPhotoUpload) -> PendingPhotoUpload) {
        _addPhotosDrafts.value = _addPhotosDrafts.value.map { item ->
            if (item.localId == localId) transform(item) else item
        }
    }

    fun reportVenuePhoto(
        venueId: String,
        photoId: String,
        reason: String,
        details: String
    ) {
        val repo = photoRepository ?: run {
            _transientNotice.value = "Photo reporting unavailable right now."
            return
        }
        val uid = (authSession.value as? AuthSessionState.Authenticated)?.uid ?: run {
            _transientNotice.value = "Sign in to report photos."
            return
        }
        viewModelScope.launch {
            repo.reportPhoto(uid, venueId, photoId, reason, details).fold(
                onSuccess = { _transientNotice.value = "Photo report submitted for review." },
                onFailure = { _transientNotice.value = "Could not submit photo report. Please try again." }
            )
        }
    }

    fun reportBarrier(
        placeId: String,
        stage: JourneyStageType,
        title: String,
        description: String,
        severity: BarrierSeverity,
        durationHours: Int
    ) {
        if (_isSubmittingBarrier.value) return
        viewModelScope.launch {
            _isSubmittingBarrier.value = true
            try {
                repository.reportBarrier(
                    placeId = placeId,
                    stage = stage,
                    title = title,
                    description = description,
                    severity = severity,
                    durationHours = durationHours
                )
                _transientNotice.value = "Temporary barrier alert posted."
            } finally {
                _isSubmittingBarrier.value = false
            }
        }
    }

    fun confirmBarrier(barrierId: String) = repository.confirmBarrier(barrierId)
    fun resolveBarrier(barrierId: String) = repository.resolveBarrier(barrierId)
    fun disputeBarrier(barrierId: String) = repository.disputeBarrier(barrierId)
    fun moderateBarrier(barrierId: String) = repository.moderateBarrier(barrierId)

    fun saveVisitPlan(
        placeId: String,
        plannedDateLabel: String,
        notes: String,
        checklist: List<VisitChecklistItem> = emptyList()
    ) {
        repository.saveOrUpdateVisitPlan(placeId, plannedDateLabel, notes, checklist)
        _transientNotice.value = "Visit plan saved offline."
    }

    fun toggleChecklistItem(placeId: String, itemId: String) =
        repository.toggleChecklistItem(placeId, itemId)

    fun addChecklistItem(placeId: String, label: String) =
        repository.addChecklistItem(placeId, label)

    fun deleteVisitPlan(placeId: String) = repository.deleteVisitPlan(placeId)

    fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        avatarIndex: Int,
        preferredProfile: AccessibilityProfile,
        bio: String
    ) {
        profileRepository.updateProfile(
            fullName = fullName,
            email = email,
            phone = phone,
            location = location,
            avatarIndex = avatarIndex,
            preferredProfile = preferredProfile,
            bio = bio
        )
        repository.invalidateAllAiSummaries()
    }

    // Auth operations
    fun resolveStartupAuth() {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.resolveStartupAuth()
        }
    }

    fun markSplashMinimumDisplayComplete() {
        authRepository?.markSplashMinimumDisplayComplete()
    }

    fun navigateAuthEntry(destination: AuthEntryDestination) {
        authRepository?.navigateEntry(destination)
    }

    fun clearAuthMessage() {
        authRepository?.clearAuthMessage()
    }

    fun retryEmailPasswordAuth() {
        authRepository?.resetEmailPasswordDisabledFlag()
    }

    fun attemptSilentSignIn(context: Context) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.attemptSilentGoogleSignIn(context)
        }
    }

    fun signInWithGoogle(context: Context) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.signInWithGoogle(context)
        }
    }

    fun signInWithEmailPassword(email: String, password: String) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.signInWithEmailPassword(email, password)
        }
    }

    fun signUpWithEmailPassword(fullName: String, email: String, password: String) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.signUpWithEmailPassword(fullName, email, password)
        }
    }

    fun sendPasswordResetEmail(email: String, onSent: () -> Unit) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            val result = repo.sendPasswordResetEmail(email)
            if (result.isSuccess) {
                onSent()
            }
        }
    }

    fun signOut(context: Context) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.signOut(context)
            _comparedPlaceIds.value = emptyList()
            _lastRemovedBookmark.value = null
            switchHistoryAccount(null)
            _recentSearches.value = emptyList()
            _searchQuery.value = ""
            _askQueryResult.value = null
            _transientNotice.value = null
        }
    }

    fun deleteAccount(context: Context) {
        val repo = authRepository ?: return
        val deletingUid = (authSession.value as? AuthSessionState.Authenticated)?.uid
        viewModelScope.launch {
            val result = repo.deleteAccount(context)
            if (result.isSuccess) {
                if (deletingUid != null) {
                    secureVault?.remove(SecureVault.recentlyViewedKeyFor(deletingUid))
                }
                _comparedPlaceIds.value = emptyList()
                _lastRemovedBookmark.value = null
                switchHistoryAccount(null)
                _transientNotice.value = "Account and cloud records deleted."
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                val dao = AccessPathDatabase.getInstance(appContext).accessPathDao()
                val vault = SecureVault(appContext)
                val firestoreSync = runCatching { FirestoreSyncRepository(appContext) }.getOrNull()
                val authRepo = AuthRepository(
                    context = appContext,
                    secureVault = vault,
                    firestoreSyncRepository = firestoreSync,
                    dao = dao
                )
                val repo = AccessPathRepository(
                    geminiService = GeminiAiService(),
                    dao = dao,
                    firestoreSync = firestoreSync
                )
                val profileRepo = UserProfileRepository(
                    dao = dao,
                    secureVault = vault,
                    firestoreSync = firestoreSync
                )
                val photoRepo = runCatching { FirebaseStoragePhotoRepository(appContext) }.getOrNull()
                return AccessPathViewModel(
                    repository = repo,
                    profileRepository = profileRepo,
                    secureVault = vault,
                    authRepository = authRepo,
                    photoRepository = photoRepo
                ) as T
            }
        }
    }
}

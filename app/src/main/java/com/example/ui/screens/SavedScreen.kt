package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccessibilityProfile
import com.example.model.PlaceWithStats
import com.example.model.SavedVisitPlan
import com.example.model.SuitabilityStatus
import com.example.model.SupportedCities
import com.example.model.VenuePhoto
import com.example.model.resolveCarouselPhotos
import com.example.ui.RemovedBookmarkUndo
import com.example.ui.auth.AuthSessionState
import com.example.ui.components.AccessPathFilterChip
import com.example.ui.components.AccessPathPageHeader
import com.example.ui.components.AccessPathSearchBar
import com.example.ui.components.AccessPathSectionHeader
import com.example.ui.components.AccessPathStatusBadge
import com.example.ui.components.RecentlyViewedCard
import com.example.ui.components.VenueImageCarousel
import com.example.ui.components.launchWalkingDirections
import com.example.ui.theme.AppElevation
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.computeAdaptiveLayoutSpec
import java.util.Locale

private enum class SavedSortOption(val label: String) {
    RECENTLY_SAVED("Recently Saved"),
    DISTANCE("Distance"),
    HIGHEST_RATED("Highest Rated")
}

@Composable
fun SavedScreen(
    savedPlaces: List<PlaceWithStats>,
    recentlyViewedPlaces: List<PlaceWithStats> = emptyList(),
    comparedPlaces: List<PlaceWithStats>,
    userProfile: AccessibilityProfile,
    authSession: AuthSessionState = AuthSessionState.Guest,
    distanceLabelFor: (PlaceWithStats) -> String? = { null },
    transientNotice: String?,
    onDismissNotice: () -> Unit,
    removedBookmarkUndo: RemovedBookmarkUndo? = null,
    onUndoRemoveBookmark: () -> Unit = {},
    onDismissRemovedBookmarkUndo: () -> Unit = {},
    onPlaceSelected: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onSaveVisitPlan: (placeId: String, dateLabel: String, notes: String) -> Unit,
    onToggleChecklistItem: (placeId: String, itemId: String) -> Unit,
    onAddChecklistItem: (placeId: String, label: String) -> Unit,
    onDeleteVisitPlan: (placeId: String) -> Unit,
    onExploreClick: () -> Unit,
    onOpenRecentlyViewed: () -> Unit = {},
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    modifier: Modifier = Modifier
) {
    var editingPlanPlace by remember { mutableStateOf<PlaceWithStats?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var suitableOnly by rememberSaveable { mutableStateOf(false) }
    var sortOption by rememberSaveable { mutableStateOf(SavedSortOption.RECENTLY_SAVED) }

    val availableCategories = remember(savedPlaces) {
        listOf("All") + savedPlaces.map { it.place.category }.distinct().sorted()
    }

    val filteredSavedPlaces = remember(savedPlaces, searchQuery, selectedCategory, suitableOnly, sortOption, userProfile) {
        val query = searchQuery.trim()
        val filtered = savedPlaces.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.place.name.contains(query, ignoreCase = true) ||
                item.place.category.contains(query, ignoreCase = true) ||
                item.place.address.contains(query, ignoreCase = true) ||
                item.place.neighborhood.contains(query, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || item.place.category.equals(selectedCategory, ignoreCase = true)
            val matchesSuitable = !suitableOnly || item.canIVisit?.status == SuitabilityStatus.SUITABLE
            matchesQuery && matchesCategory && matchesSuitable
        }
        when (sortOption) {
            SavedSortOption.RECENTLY_SAVED -> filtered
            SavedSortOption.HIGHEST_RATED -> filtered.sortedByDescending { it.personalizedScore(userProfile) }
            SavedSortOption.DISTANCE -> filtered.sortedBy { stats ->
                val city = SupportedCities.byId(stats.place.cityId)
                SupportedCities.haversineKm(city.centerLat, city.centerLng, stats.place.lat, stats.place.lng)
            }
        }
    }

    val safeTopAndHorizontal = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("saved_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeTopAndHorizontal),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(maxWidth, LocalDensity.current.fontScale)
            val horizontalPad = layoutSpec.horizontalPadding
            val recentCardWidth = (maxWidth * 0.72f).coerceIn(240.dp, 280.dp)
            val savedColumns = layoutSpec.gridColumns.coerceIn(1, 2)
            val savedRows = remember(filteredSavedPlaces, savedColumns) {
                filteredSavedPlaces.chunked(savedColumns)
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = layoutSpec.maxContentWidth)
                    .fillMaxSize()
                    .testTag("saved_lazy_list"),
                contentPadding = PaddingValues(
                    top = 0.dp,
                    bottom = AppSpacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                // Standardized Header + Compact Sync Status
                item {
                    Column {
                        AccessPathPageHeader(
                            title = stringResource(R.string.saved_header_title),
                            subtitle = stringResource(R.string.saved_header_subtitle),
                            countBadge = if (savedPlaces.isNotEmpty()) "${savedPlaces.size} saved" else null,
                            horizontalPadding = horizontalPad,
                            topSpacing = AppSpacing.topBreathing,
                            bottomSpacing = AppSpacing.md,
                            titleTestTag = "saved_header_title"
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when (authSession) {
                                is AuthSessionState.Authenticated -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                AuthSessionState.Guest -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = if (authSession is AuthSessionState.Authenticated) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when (authSession) {
                                        is AuthSessionState.Authenticated -> "Synced to your account via Firestore"
                                        AuthSessionState.Guest -> "Stored securely on this device"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Undo Bookmark Removal Confirmation Bar
                if (removedBookmarkUndo != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad)
                                .testTag("saved_undo_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = AppSpacing.md, end = AppSpacing.xs, top = AppSpacing.xs, bottom = AppSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Removed ${removedBookmarkUndo.placeName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onUndoRemoveBookmark,
                                    modifier = Modifier
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("saved_undo_remove_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_undo),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = onDismissRemovedBookmarkUndo,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss undo notice",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (transientNotice != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = AppSpacing.md, end = AppSpacing.xs, top = AppSpacing.xs, bottom = AppSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = transientNotice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissNotice,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss message")
                                }
                            }
                        }
                    }
                }

                // Compact Search, Filter & Sort Controls (only when saved venues exist)
                if (savedPlaces.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            AccessPathSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = stringResource(R.string.saved_search_placeholder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalPad)
                                    .testTag("saved_search_bar")
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    AccessPathFilterChip(
                                        selected = sortOption != SavedSortOption.RECENTLY_SAVED,
                                        label = "Sort: ${sortOption.label}",
                                        onClick = {
                                            val nextIdx = (sortOption.ordinal + 1) % SavedSortOption.entries.size
                                            sortOption = SavedSortOption.entries[nextIdx]
                                        },
                                        modifier = Modifier.testTag("saved_sort_chip")
                                    )
                                }
                                item {
                                    AccessPathFilterChip(
                                        selected = suitableOnly,
                                        label = "Suitable Only",
                                        onClick = { suitableOnly = !suitableOnly },
                                        modifier = Modifier.testTag("saved_suitable_chip")
                                    )
                                }
                                items(availableCategories, key = { "cat_$it" }) { cat ->
                                    AccessPathFilterChip(
                                        selected = selectedCategory == cat,
                                        label = cat,
                                        onClick = { selectedCategory = cat }
                                    )
                                }
                            }
                        }
                    }
                }

                // Side-by-side comparison matrix (up to 3 venues)
                if (comparedPlaces.isNotEmpty()) {
                    item {
                        CompareVenuesCard(
                            comparedPlaces = comparedPlaces,
                            userProfile = userProfile,
                            onRemove = onToggleCompare,
                            onClear = onClearCompare,
                            onOpenVenue = onPlaceSelected,
                            modifier = Modifier.padding(horizontal = horizontalPad)
                        )
                    }
                }

                // Saved Venues List or Centered Empty State
                if (savedPlaces.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 340.dp)
                                .padding(horizontal = horizontalPad, vertical = AppSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("saved_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.xxl),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.saved_empty_title),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.saved_empty_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Button(
                                        onClick = onExploreClick,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .heightIn(min = AppSpacing.minTouchTarget)
                                            .testTag("saved_empty_explore_button")
                                    ) {
                                        Text(stringResource(R.string.action_explore_venues))
                                    }
                                }
                            }
                        }
                    }
                } else if (filteredSavedPlaces.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad)
                                .testTag("saved_filtered_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(AppSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Text(
                                    text = "No matching saved venues",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Try adjusting your search or filter selections.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = "All"
                                        suitableOnly = false
                                    },
                                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                                ) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }
                } else if (savedColumns == 1) {
                    items(filteredSavedPlaces, key = { it.place.id }) { placeStats ->
                        val isCompared = comparedPlaces.any { it.place.id == placeStats.place.id }
                        SavedPlaceCard(
                            placeStats = placeStats,
                            remotePhotos = venuePhotosByPlaceId[placeStats.place.id].orEmpty(),
                            userProfile = userProfile,
                            isCompared = isCompared,
                            distanceLabel = distanceLabelFor(placeStats),
                            onOpenDetails = { onPlaceSelected(placeStats.place.id) },
                            onToggleBookmark = { onToggleBookmark(placeStats.place.id) },
                            onToggleCompare = { onToggleCompare(placeStats.place.id) },
                            onManageVisitPlan = { editingPlanPlace = placeStats },
                            onToggleChecklistItem = { itemId ->
                                onToggleChecklistItem(placeStats.place.id, itemId)
                            },
                            modifier = Modifier.padding(horizontal = horizontalPad)
                        )
                    }
                } else {
                    items(savedRows, key = { row -> row.joinToString("_") { it.place.id } }) { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(layoutSpec.gridSpacing)
                        ) {
                            rowItems.forEach { placeStats ->
                                val isCompared = comparedPlaces.any { it.place.id == placeStats.place.id }
                                SavedPlaceCard(
                                    placeStats = placeStats,
                                    remotePhotos = venuePhotosByPlaceId[placeStats.place.id].orEmpty(),
                                    userProfile = userProfile,
                                    isCompared = isCompared,
                                    distanceLabel = distanceLabelFor(placeStats),
                                    onOpenDetails = { onPlaceSelected(placeStats.place.id) },
                                    onToggleBookmark = { onToggleBookmark(placeStats.place.id) },
                                    onToggleCompare = { onToggleCompare(placeStats.place.id) },
                                    onManageVisitPlan = { editingPlanPlace = placeStats },
                                    onToggleChecklistItem = { itemId ->
                                        onToggleChecklistItem(placeStats.place.id, itemId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(savedColumns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Consistent photo-backed Recently Viewed Strip
                if (recentlyViewedPlaces.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            AccessPathSectionHeader(
                                title = stringResource(R.string.recent_header_title),
                                actionLabel = stringResource(R.string.action_view_all),
                                onActionClick = onOpenRecentlyViewed,
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(recentlyViewedPlaces.take(6), key = { "recent_${it.place.id}" }) { recent ->
                                    RecentlyViewedCard(
                                        placeStats = recent,
                                        remotePhotos = venuePhotosByPlaceId[recent.place.id].orEmpty(),
                                        distanceLabel = distanceLabelFor(recent),
                                        onClick = { onPlaceSelected(recent.place.id) },
                                        onToggleBookmark = { onToggleBookmark(recent.place.id) },
                                        cardTestTagPrefix = "saved_recent_card",
                                        modifier = Modifier.width(recentCardWidth)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPlanPlace?.let { placeStats ->
        VisitPlanSheet(
            placeName = placeStats.place.name,
            existingPlan = placeStats.visitPlan,
            onDismiss = { editingPlanPlace = null },
            onSave = { dateLabel, notes ->
                onSaveVisitPlan(placeStats.place.id, dateLabel, notes)
                editingPlanPlace = null
            },
            onAddChecklistItem = { label ->
                onAddChecklistItem(placeStats.place.id, label)
            },
            onToggleChecklistItem = { itemId ->
                onToggleChecklistItem(placeStats.place.id, itemId)
            },
            onDeletePlan = {
                onDeleteVisitPlan(placeStats.place.id)
                editingPlanPlace = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedPlaceCard(
    placeStats: PlaceWithStats,
    remotePhotos: List<VenuePhoto> = emptyList(),
    userProfile: AccessibilityProfile,
    isCompared: Boolean,
    distanceLabel: String?,
    onOpenDetails: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleCompare: () -> Unit,
    onManageVisitPlan: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val place = placeStats.place
    val score = placeStats.personalizedScore(userProfile)
    val carouselPhotos = remember(place, remotePhotos) { place.resolveCarouselPhotos(remotePhotos) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("saved_place_card_${place.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed 16:9 automatic photo carousel with category pill & neon-green active bookmark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                VenueImageCarousel(
                    photos = carouselPhotos,
                    venueName = place.name,
                    autoPlayIntervalMs = 3000L,
                    showControls = true,
                    useThumbnails = true,
                    onPhotoClick = { onOpenDetails() },
                    onAddPhotoClick = onOpenDetails,
                    testTagPrefix = "saved_carousel_${place.id}",
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(AppSpacing.sm)
                ) {
                    Text(
                        text = place.category,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(AppSpacing.xs)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("saved_remove_bookmark_${place.id}")
                    ) {
                        Icon(
                            imageVector = if (place.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (place.isBookmarked) {
                                stringResource(R.string.cd_remove_saved, place.name)
                            } else {
                                stringResource(R.string.cd_save_venue, place.name)
                            },
                            tint = if (place.isBookmarked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = AppSpacing.sm)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", score),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                append(place.neighborhood.ifBlank { place.address })
                                if (place.address.isNotBlank() && place.neighborhood.isNotBlank()) {
                                    append(" • ")
                                    append(place.address)
                                }
                                if (!distanceLabel.isNullOrBlank()) {
                                    append(" • ")
                                    append(distanceLabel)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    placeStats.canIVisit?.let { assessment ->
                        Box(modifier = Modifier.padding(top = 4.dp)) {
                            AccessPathStatusBadge(
                                status = assessment.status,
                                matchPercentage = assessment.matchPercentage
                            )
                        }
                    }
                }

                placeStats.visitPlan?.let { plan ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Text(
                                text = "Offline Visit Plan • ${plan.plannedDateLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (plan.notes.isNotBlank()) {
                                Text(
                                    text = plan.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            plan.checklist.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .clickable { onToggleChecklistItem(item.id) }
                                        .testTag("checklist_item_${place.id}_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = if (item.isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = if (item.isChecked) "Checked" else "Unchecked",
                                        tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Actions: View Details + Directions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("saved_view_details_${place.id}")
                    ) {
                        Text("View Details", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { launchWalkingDirections(context, place) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("saved_directions_${place.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Directions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions", maxLines = 1)
                    }
                }

                // Secondary Actions: Compare + Visit Plan Checklist
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = onToggleCompare,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("compare_toggle_${place.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCompared) "In Compare" else "Compare")
                    }

                    OutlinedButton(
                        onClick = onManageVisitPlan,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("visit_plan_button_${place.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (placeStats.visitPlan == null) "Create Checklist" else "Edit Plan")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareVenuesCard(
    comparedPlaces: List<PlaceWithStats>,
    userProfile: AccessibilityProfile,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onOpenVenue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compare_venues_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Compare Venues (${comparedPlaces.size}/3)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text("Clear")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                comparedPlaces.forEach { stats ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .width(220.dp)
                            .clickable { onOpenVenue(stats.place.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stats.place.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemove(stats.place.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove from compare", modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider()
                            CompareMetric("Can I Visit", stats.canIVisit?.status?.label ?: "Unknown")
                            CompareMetric("Profile Score", "${String.format(Locale.US, "%.1f", stats.personalizedScore(userProfile))} / 5")
                            CompareMetric("Step-Free", String.format(Locale.US, "%.1f", stats.stepFreeScore))
                            CompareMetric("Washrooms", String.format(Locale.US, "%.1f", stats.washroomsScore))
                            CompareMetric("Quiet Zone", when (stats.place.sensoryDetails?.quietSpaceAvailable) {
                                true -> "Available"
                                false -> "None"
                                null -> "Unknown"
                            })
                            CompareMetric("Open Alerts", "${stats.activeBarriers.size}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareMetric(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitPlanSheet(
    placeName: String,
    existingPlan: SavedVisitPlan?,
    onDismiss: () -> Unit,
    onSave: (plannedDateLabel: String, notes: String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeletePlan: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateLabel by remember { mutableStateOf(existingPlan?.plannedDateLabel ?: "This Weekend") }
    var notes by remember { mutableStateOf(existingPlan?.notes ?: "") }
    var newItemText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("visit_plan_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .padding(bottom = AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Visit Plan & Checklist",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = placeName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (existingPlan != null) {
                    IconButton(
                        onClick = onDeletePlan,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete visit plan",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = dateLabel,
                onValueChange = { dateLabel = it },
                label = { Text("Planned Visit Window") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_plan_date_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal Arrival Notes (stored locally)") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_plan_notes_input")
            )

            if (existingPlan != null) {
                Text("Checklist Items", style = MaterialTheme.typography.labelLarge)
                existingPlan.checklist.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .clickable { onToggleChecklistItem(item.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Icon(
                            imageVector = if (item.isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                        Text(item.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        placeholder = { Text("Add checklist reminder...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (newItemText.isNotBlank()) {
                                onAddChecklistItem(newItemText)
                                newItemText = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add checklist item")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text("Close")
                }
                Button(
                    onClick = { onSave(dateLabel, notes) },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("save_visit_plan_button")
                ) {
                    Text("Save Offline Plan")
                }
            }
        }
    }
}

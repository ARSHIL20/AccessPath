package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.PlaceWithStats
import com.example.model.SupportedCities
import com.example.model.VenuePhoto
import com.example.ui.components.AccessPathFilterChip
import com.example.ui.components.AccessPathPageHeader
import com.example.ui.components.AccessPathSearchBar
import com.example.ui.components.InteractiveVenuesMap
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.computeAdaptiveLayoutSpec

@Composable
fun MapScreen(
    places: List<PlaceWithStats>,
    userProfile: AccessibilityProfile,
    selectedPlaceId: String?,
    onSelectMapPlace: (String?) -> Unit,
    mapZoom: Float,
    mapPan: Offset,
    onMapCameraChanged: (Float, Offset) -> Unit,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onPlaceSelected: (String) -> Unit,
    onOpenListView: () -> Unit,
    onResetFilters: () -> Unit,
    activeCity: AppCity = SupportedCities.SAN_FRANCISCO,
    searchQuery: String = "",
    onSearchQueryChanged: (String) -> Unit = {},
    selectedCategories: Set<AccessibilityCategory> = emptySet(),
    onToggleCategory: (AccessibilityCategory) -> Unit = {},
    onlySuitableFilter: Boolean = false,
    onToggleOnlySuitable: (Boolean) -> Unit = {},
    onlyParkingFilter: Boolean = false,
    onToggleOnlyParking: (Boolean) -> Unit = {},
    distanceLabelFor: ((PlaceWithStats) -> String?)? = null,
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    onToggleBookmark: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val safeTopAndHorizontal = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    )

    if (isFullscreen) {
        BackHandler { onToggleFullscreen() }
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = modifier
                .fillMaxSize()
                .testTag("fullscreen_map_container")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(safeTopAndHorizontal)
                    .navigationBarsPadding()
            ) {
                InteractiveVenuesMap(
                    places = places,
                    activeCity = activeCity,
                    userProfile = userProfile,
                    onPlaceSelected = onPlaceSelected,
                    selectedPlaceId = selectedPlaceId,
                    onSelectMapPlace = onSelectMapPlace,
                    initialZoom = mapZoom,
                    initialPan = mapPan,
                    onCameraChanged = onMapCameraChanged,
                    isFullscreen = true,
                    onToggleFullscreen = onToggleFullscreen,
                    onOpenListView = onOpenListView,
                    onResetFilters = onResetFilters,
                    distanceLabelFor = distanceLabelFor,
                    venuePhotosByPlaceId = venuePhotosByPlaceId,
                    onToggleBookmark = onToggleBookmark
                )
            }
        }
        return
    }

    val isAllSelected = selectedCategories.isEmpty() && !onlySuitableFilter && !onlyParkingFilter

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("map_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeTopAndHorizontal)
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(
                availableWidthDp = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )

            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = androidx.compose.ui.Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = layoutSpec.maxContentWidth)
                            .fillMaxWidth()
                    ) {
                        // Properly inset header matching Saved Venues & Recently Viewed
                        AccessPathPageHeader(
                            title = stringResource(R.string.map_header_title),
                            subtitle = "${places.size} venues • ${activeCity.shortName} • ${userProfile.title}",
                            horizontalPadding = layoutSpec.horizontalPadding,
                            topSpacing = AppSpacing.topBreathing,
                            bottomSpacing = AppSpacing.md,
                            titleTestTag = "map_header_title",
                            actions = {
                                OutlinedButton(
                                    onClick = onOpenListView,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .heightIn(min = AppSpacing.minTouchTarget)
                                        .testTag("map_switch_to_list_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Explore", maxLines = 1)
                                }
                            }
                        )

                        // Search Bar
                        AccessPathSearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChanged,
                            placeholder = stringResource(R.string.map_search_placeholder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = layoutSpec.horizontalPadding)
                                .testTag("map_search_bar")
                        )

                        // Compact horizontal filter chips
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = AppSpacing.sm, bottom = AppSpacing.md)
                                .testTag("map_filter_chips_row"),
                            contentPadding = PaddingValues(horizontal = layoutSpec.horizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            item {
                                AccessPathFilterChip(
                                    selected = isAllSelected,
                                    label = "All Places",
                                    leadingIcon = Icons.Default.Apps,
                                    onClick = onResetFilters,
                                    modifier = Modifier.testTag("map_chip_all")
                                )
                            }
                            item {
                                AccessPathFilterChip(
                                    selected = onlySuitableFilter,
                                    label = "Wheelchair Accessible",
                                    leadingIcon = Icons.AutoMirrored.Filled.Accessible,
                                    onClick = { onToggleOnlySuitable(!onlySuitableFilter) },
                                    modifier = Modifier.testTag("map_chip_wheelchair")
                                )
                            }
                            item {
                                AccessPathFilterChip(
                                    selected = selectedCategories.contains(AccessibilityCategory.STEP_FREE),
                                    label = "Step-Free Access",
                                    leadingIcon = AccessibilityCategory.STEP_FREE.icon,
                                    onClick = { onToggleCategory(AccessibilityCategory.STEP_FREE) },
                                    modifier = Modifier.testTag("map_chip_step_free")
                                )
                            }
                            item {
                                AccessPathFilterChip(
                                    selected = onlyParkingFilter,
                                    label = "Accessible Parking",
                                    leadingIcon = Icons.Default.LocalParking,
                                    onClick = { onToggleOnlyParking(!onlyParkingFilter) },
                                    modifier = Modifier.testTag("map_chip_parking")
                                )
                            }
                            item {
                                AccessPathFilterChip(
                                    selected = selectedCategories.contains(AccessibilityCategory.LIFTS),
                                    label = "Elevators",
                                    leadingIcon = Icons.Default.Elevator,
                                    onClick = { onToggleCategory(AccessibilityCategory.LIFTS) },
                                    modifier = Modifier.testTag("map_chip_elevators")
                                )
                            }
                            item {
                                AccessPathFilterChip(
                                    selected = selectedCategories.contains(AccessibilityCategory.ACCESSIBLE_WASHROOMS),
                                    label = "Accessible Washrooms",
                                    leadingIcon = Icons.Default.Wc,
                                    onClick = { onToggleCategory(AccessibilityCategory.ACCESSIBLE_WASHROOMS) },
                                    modifier = Modifier.testTag("map_chip_washrooms")
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Flexible map container occupying remaining height cleanly above bottom nav
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("map_canvas_container")
                ) {
                    InteractiveVenuesMap(
                        places = places,
                        activeCity = activeCity,
                        userProfile = userProfile,
                        onPlaceSelected = onPlaceSelected,
                        selectedPlaceId = selectedPlaceId,
                        onSelectMapPlace = onSelectMapPlace,
                        initialZoom = mapZoom,
                        initialPan = mapPan,
                        onCameraChanged = onMapCameraChanged,
                        isFullscreen = false,
                        onToggleFullscreen = onToggleFullscreen,
                        onOpenListView = onOpenListView,
                        onResetFilters = onResetFilters,
                        distanceLabelFor = distanceLabelFor,
                        venuePhotosByPlaceId = venuePhotosByPlaceId,
                        onToggleBookmark = onToggleBookmark,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

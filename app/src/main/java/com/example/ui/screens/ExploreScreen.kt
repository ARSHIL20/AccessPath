package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AskAccessPathResult
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.PlaceWithStats
import com.example.model.SupportedCities
import com.example.model.VenueCategoryFilter
import com.example.model.resolveImageRes
import com.example.ui.SortOption
import com.example.ui.components.AccessPathBottomSheet
import com.example.ui.components.AccessPathButton
import com.example.ui.components.AccessPathEmptyState
import com.example.ui.components.AccessPathFilterChip
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.AccessPathSearchBar
import com.example.ui.components.AccessPathSectionHeader
import com.example.ui.components.AccessPathStatusBadge
import com.example.ui.components.AccessPathVenueCard
import com.example.ui.components.AddPlaceSheet
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalReducedMotion
import com.example.model.AddVenueFormPayload
import com.example.model.VenuePhoto
import com.example.ui.theme.computeAdaptiveLayoutSpec
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

/**
 * Dedicated Explore Screen: full searchable venue catalog, category & accessibility filters,
 * Grid/List view toggle, city selector, Ask AccessPath assistant, and Add Place FAB.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    places: List<PlaceWithStats>,
    allCityPlaces: List<PlaceWithStats>,
    selectedCity: AppCity,
    onSelectCity: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onRecordRecentSearch: (String) -> Unit,
    selectedVenueCategory: VenueCategoryFilter,
    onSelectVenueCategory: (VenueCategoryFilter) -> Unit,
    selectedCategories: Set<AccessibilityCategory>,
    onToggleCategory: (AccessibilityCategory) -> Unit,
    onlySuitableFilter: Boolean,
    onToggleOnlySuitable: (Boolean) -> Unit,
    onClearFilters: () -> Unit,
    sortOption: SortOption,
    onSortOptionChanged: (SortOption) -> Unit,
    userProfile: AccessibilityProfile,
    activePassportName: String,
    distanceLabelFor: (PlaceWithStats) -> String?,
    askQueryResult: AskAccessPathResult?,
    isAskLoading: Boolean,
    onSubmitAskQuery: (String) -> Unit,
    onClearAskResult: () -> Unit,
    initialScrollIndex: Int,
    onScrollIndexChanged: (Int) -> Unit,
    onPlaceSelected: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    isSubmittingPlace: Boolean,
    onAddPlace: (
        name: String,
        category: String,
        address: String,
        neighborhood: String,
        description: String,
        tags: Set<AccessibilityCategory>,
        amenities: List<String>,
        hours: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onAddPlaceFromForm: ((AddVenueFormPayload) -> Unit)? = null,
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddPlaceSheet by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showCitySheet by rememberSaveable { mutableStateOf(false) }
    var showAskSheet by rememberSaveable { mutableStateOf(false) }
    var isCompactList by rememberSaveable { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onSearchQueryChanged(spoken)
                onRecordRecentSearch(spoken)
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search accessible places in ${selectedCity.shortName}")
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Voice search is not available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index -> onScrollIndexChanged(index) }
    }

    val activeFilterCount = selectedCategories.size +
        (if (onlySuitableFilter) 1 else 0) +
        (if (selectedVenueCategory != VenueCategoryFilter.ALL) 1 else 0) +
        (if (sortOption != SortOption.RECOMMENDED) 1 else 0)

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen"),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddPlaceSheet = true },
                icon = { Icon(Icons.Default.AddLocationAlt, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add_place)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_place")
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(
                availableWidthDp = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )
            val cardColumns = if (isCompactList) 1 else layoutSpec.gridColumns
            val chunkedPlaces = remember(places, cardColumns) { places.chunked(cardColumns) }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = layoutSpec.maxContentWidth)
                        .fillMaxSize()
                        .testTag("places_lazy_list"),
                    contentPadding = PaddingValues(
                        start = layoutSpec.horizontalPadding,
                        end = layoutSpec.horizontalPadding,
                        top = AppSpacing.md,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.nav_explore),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .semantics { heading() }
                                    .testTag("explore_main_heading")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                            ) {
                                Surface(
                                    onClick = { showCitySheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("explore_city_selector")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationCity,
                                            contentDescription = "Selected city",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = selectedCity.shortName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Change city",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { isCompactList = !isCompactList },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("explore_layout_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isCompactList) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                                        contentDescription = if (isCompactList) "Switch to card view" else "Switch to list view",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AccessPathSearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChanged,
                            placeholder = stringResource(R.string.home_search_placeholder),
                            onVoiceSearchClick = ::launchVoiceSearch,
                            onFilterClick = { showFilterSheet = true },
                            activeFilterCount = activeFilterCount
                        )
                    }

                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_venue_categories_row")
                        ) {
                            items(VenueCategoryFilter.entries, key = { it.id }) { category ->
                                AccessPathFilterChip(
                                    selected = selectedVenueCategory == category,
                                    label = category.label,
                                    leadingIcon = category.icon,
                                    onClick = { onSelectVenueCategory(category) },
                                    modifier = Modifier.testTag("venue_cat_${category.id}")
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showAskSheet = true },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("ask_accesspath_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                Text(
                                    text = stringResource(R.string.action_ask_accesspath),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    item {
                        AccessPathSectionHeader(
                            title = "${places.size} of ${allCityPlaces.size} places",
                            subtitle = if (allCityPlaces.any { it.place.isSampleData }) selectedCity.sampleDataDisclaimer else null,
                            actionLabel = if (activeFilterCount > 0 || searchQuery.isNotBlank()) "Reset" else null,
                            onActionClick = if (activeFilterCount > 0 || searchQuery.isNotBlank()) {
                                {
                                    onSearchQueryChanged("")
                                    onClearFilters()
                                    onSortOptionChanged(SortOption.RECOMMENDED)
                                }
                            } else null
                        )
                    }

                    if (places.isEmpty()) {
                        item {
                            AccessPathEmptyState(
                                title = "No matching places found",
                                description = "Adjust your search or filters, or switch cities.",
                                actionLabel = "Clear all filters",
                                onAction = {
                                    onSearchQueryChanged("")
                                    onClearFilters()
                                    onSortOptionChanged(SortOption.RECOMMENDED)
                                },
                                modifier = Modifier.testTag("empty_places_state")
                            )
                        }
                    } else if (isCompactList) {
                        items(places, key = { "list_${it.place.id}" }) { placeStats ->
                            CompactExploreListRow(
                                placeStats = placeStats,
                                distanceLabel = distanceLabelFor(placeStats),
                                onClick = {
                                    if (searchQuery.isNotBlank()) onRecordRecentSearch(searchQuery)
                                    onPlaceSelected(placeStats.place.id)
                                }
                            )
                        }
                    } else {
                        items(
                            items = chunkedPlaces,
                            key = { row -> row.joinToString("_") { it.place.id } }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(layoutSpec.gridSpacing)
                            ) {
                                rowItems.forEach { placeStats ->
                                    AccessPathVenueCard(
                                        placeStats = placeStats,
                                        userProfile = userProfile,
                                        distanceLabel = distanceLabelFor(placeStats),
                                        remotePhotos = venuePhotosByPlaceId[placeStats.place.id].orEmpty(),
                                        onClick = {
                                            if (searchQuery.isNotBlank()) onRecordRecentSearch(searchQuery)
                                            onPlaceSelected(placeStats.place.id)
                                        },
                                        onToggleBookmark = { onToggleBookmark(placeStats.place.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(cardColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        AccessPathBottomSheet(onDismissRequest = { showCitySheet = false }) {
            Text("Select City", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(AppSpacing.md))
            SupportedCities.allCities.forEach { city ->
                val isSelected = city.id == selectedCity.id
                Surface(
                    onClick = {
                        onSelectCity(city.id)
                        showCitySheet = false
                    },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(city.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                city.regionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        AccessPathBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Text("Filters & Sorting", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(AppSpacing.md))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSpacing.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Suitable for me only", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Matches essentials for $activePassportName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = onlySuitableFilter, onCheckedChange = onToggleOnlySuitable)
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text("Accessibility Features", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(AppSpacing.sm))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                AccessibilityCategory.entries.forEach { cat ->
                    val selected = selectedCategories.contains(cat)
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleCategory(cat) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (selected) Icons.Default.Check else cat.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(cat.shortName) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text("Sort Order", style = MaterialTheme.typography.titleSmall)
            SortOption.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .clickable { onSortOptionChanged(option) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = sortOption == option, onClick = { onSortOptionChanged(option) })
                    Text(option.label, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                AccessPathButton(
                    text = "Reset",
                    onClick = {
                        onClearFilters()
                        onSortOptionChanged(SortOption.RECOMMENDED)
                    },
                    isSecondary = true,
                    modifier = Modifier.weight(1f)
                )
                AccessPathButton(
                    text = "Apply (${places.size})",
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }

    if (showAskSheet) {
        var askInput by rememberSaveable { mutableStateOf("") }
        AccessPathBottomSheet(
            onDismissRequest = {
                showAskSheet = false
                onClearAskResult()
            },
            modifier = Modifier.testTag("ask_accesspath_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Ask AccessPath", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Answers grounded in loaded ${selectedCity.shortName} venues and alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(AppSpacing.md))

            val quickPrompts = listOf("Step-free places?", "Quiet sensory zones?", "Any lift barriers?")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                quickPrompts.forEach { prompt ->
                    FilterChip(
                        selected = askInput == prompt,
                        onClick = {
                            askInput = prompt
                            onSubmitAskQuery(prompt)
                        },
                        label = { Text(prompt) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))
            OutlinedTextField(
                value = askInput,
                onValueChange = { askInput = it },
                label = { Text("Ask an accessibility question") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ask_accesspath_input")
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Button(
                onClick = { onSubmitAskQuery(askInput) },
                enabled = !isAskLoading && askInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("ask_accesspath_submit")
            ) {
                if (isAskLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text("Checking venues...")
                } else {
                    Text("Ask")
                }
            }

            if (askQueryResult != null) {
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_accesspath_result")
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Text(
                            text = if (askQueryResult.isCloudAi) "Cloud AI Answer" else "On-Device Grounded Answer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = askQueryResult.answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showAddPlaceSheet) {
        AddPlaceSheet(
            isSubmitting = isSubmittingPlace,
            activeCity = selectedCity,
            onDismiss = { showAddPlaceSheet = false },
            onAddPlace = { payload ->
                if (onAddPlaceFromForm != null) {
                    onAddPlaceFromForm(payload)
                } else {
                    onAddPlace(
                        payload.name,
                        payload.category,
                        payload.address,
                        payload.city,
                        payload.description,
                        emptySet(),
                        emptyList(),
                        payload.openingHours
                    )
                }
                showAddPlaceSheet = false
            }
        )
    }
}

@Composable
private fun CompactExploreListRow(
    placeStats: PlaceWithStats,
    distanceLabel: String?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val place = placeStats.place
    val photoRes = remember(place.id, place.imageDrawableRes, place.category) { place.resolveImageRes() }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(photoRes).crossfade(!reducedMotion).build(),
                contentDescription = stringResource(R.string.cd_venue_photo, place.name),
                placeholder = painterResource(id = R.drawable.img_public_library_1791713499087),
                error = painterResource(id = R.drawable.img_public_library_1791713499087),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = buildString {
                            append(place.neighborhood)
                            if (!distanceLabel.isNullOrBlank()) append(" • $distanceLabel")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    placeStats.canIVisit?.let { AccessPathStatusBadge(it.status, matchPercentage = it.matchPercentage) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(String.format(Locale.US, "%.1f", placeStats.overallScore), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

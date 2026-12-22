package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.PlaceWithStats
import com.example.model.SuitabilityStatus
import com.example.model.SupportedCities
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.outlined.Directions
import com.example.model.VenuePhoto
import com.example.model.resolveCarouselPhotos
import com.example.ui.components.VenueImageCarousel
import com.example.ui.components.launchWalkingDirections
import com.example.model.resolveImageRes
import com.example.ui.auth.AuthSessionState
import com.example.ui.components.AccessPathBottomSheet
import com.example.ui.components.AccessPathButton
import com.example.ui.components.AccessPathLogo
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.AccessPathSearchBar
import com.example.ui.components.AccessPathSectionHeader
import com.example.ui.components.AccessPathStatusBadge
import com.example.ui.components.RecentlyViewedCard
import com.example.ui.theme.AppIconSize
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.computeAdaptiveLayoutSpec
import java.util.Locale

/**
 * Minimal, task-focused Home Screen:
 * - No greetings, no bloated banners, no duplicate stats, no full catalog dump.
 * - Top bar (logo + alerts icon + profile avatar)
 * - Location selector + Search bar
 * - Primary Accessible Route / Map card
 * - 4 balanced Quick Actions (Find Route, Nearby, Report Barrier, Saved)
 * - Max 3 Photo & Place preview cards with "View All" -> Explore
 * - Optional compact Recent row when non-empty
 */
@Composable
fun HomeScreen(
    allCityPlaces: List<PlaceWithStats>,
    recentlyViewedPlaces: List<PlaceWithStats> = emptyList(),
    selectedCity: AppCity,
    onSelectCity: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    recentSearches: List<String>,
    onRecordRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    authSession: AuthSessionState,
    userFullName: String,
    userProfile: AccessibilityProfile,
    activePassportName: String,
    distanceLabelFor: (PlaceWithStats) -> String?,
    onOpenExploreTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onOpenSavedTab: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRecentlyViewed: () -> Unit = {},
    onPlaceSelected: (String) -> Unit,
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    onToggleBookmark: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCitySheet by rememberSaveable { mutableStateOf(false) }
    var showReportPickerSheet by rememberSaveable { mutableStateOf(false) }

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
                onOpenExploreTab()
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search accessible places in ${selectedCity.shortName}")
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            Toast.makeText(
                context,
                "Voice search is not available on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val activeAlertsCount = remember(allCityPlaces) {
        allCityPlaces.sumOf { it.activeBarriers.size }
    }

    val featuredPlaces = remember(allCityPlaces) {
        allCityPlaces
            .sortedByDescending { place ->
                val suitBonus = when (place.canIVisit?.status) {
                    SuitabilityStatus.SUITABLE -> 100
                    SuitabilityStatus.PARTIALLY_SUITABLE -> 60
                    else -> 20
                }
                suitBonus + (place.overallScore * 10).toInt()
            }
            .take(3)
    }

    val autocompleteMatches = remember(searchQuery, allCityPlaces) {
        val q = searchQuery.trim()
        if (q.length < 2) emptyList()
        else allCityPlaces.filter {
            it.place.name.contains(q, ignoreCase = true) ||
                it.place.category.contains(q, ignoreCase = true) ||
                it.place.neighborhood.contains(q, ignoreCase = true)
        }.take(4)
    }

    val avatarInitials = remember(userFullName, authSession) {
        if (authSession is AuthSessionState.Authenticated) {
            userFullName.trim().split(" ")
                .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
                .take(2)
                .joinToString("")
                .ifBlank { "U" }
        } else {
            ""
        }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(
                availableWidthDp = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )
            val featuredColumns = layoutSpec.gridColumns.coerceIn(1, 3)
            val featuredRows = remember(featuredPlaces, featuredColumns) {
                featuredPlaces.chunked(featuredColumns)
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = layoutSpec.maxContentWidth)
                    .fillMaxSize()
                    .testTag("home_lazy_list"),
                contentPadding = PaddingValues(
                    start = layoutSpec.horizontalPadding,
                    end = layoutSpec.horizontalPadding,
                    top = AppSpacing.md,
                    bottom = AppSpacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
            // 1. Compact Top App Bar (Logo + Name left, Alerts + Profile right — NO greeting!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AccessPathLogo(
                        showWordmark = true,
                        showTagline = false,
                        markSize = AppIconSize.brandCompact
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            if (activeAlertsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenProfileTab,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("home_profile_avatar_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (avatarInitials.isNotBlank()) {
                                    Text(
                                        text = avatarInitials,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = stringResource(R.string.cd_open_profile),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Location Selector & Search Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = { showCitySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("home_city_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Selected city",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = selectedCity.shortName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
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

                        Text(
                            text = activePassportName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AccessPathSearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChanged,
                        placeholder = stringResource(R.string.home_search_placeholder),
                        onVoiceSearchClick = ::launchVoiceSearch,
                        onFilterClick = onOpenExploreTab
                    )

                    if (autocompleteMatches.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                autocompleteMatches.forEachIndexed { idx, match ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onRecordRecentSearch(match.place.name)
                                                onPlaceSelected(match.place.id)
                                            }
                                            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = match.place.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${match.place.category} • ${match.place.neighborhood}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Open ${match.place.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (idx < autocompleteMatches.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (searchQuery.isBlank() && recentSearches.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Recent searches",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            recentSearches.take(4).forEach { term ->
                                InputChip(
                                    selected = false,
                                    onClick = {
                                        onSearchQueryChanged(term)
                                        onOpenExploreTab()
                                    },
                                    label = { Text(term, style = MaterialTheme.typography.labelMedium) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Remove $term",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onRemoveRecentSearch(term) }
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 36.dp)
                                )
                            }
                            TextButton(onClick = onClearRecentSearches) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 3. Primary Feature Card: Accessible Route & Map Entry
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_primary_route_card")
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Map,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Accessible Map",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${allCityPlaces.size} places in ${selectedCity.shortName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            AccessPathButton(
                                text = stringResource(R.string.action_find_route),
                                onClick = onOpenMapTab,
                                leadingIcon = Icons.Default.Map,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_find_route_button")
                            )
                            AccessPathButton(
                                text = stringResource(R.string.action_nearby_places),
                                onClick = onOpenExploreTab,
                                isSecondary = true,
                                leadingIcon = Icons.Default.Explore,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_nearby_places_button")
                            )
                        }
                    }
                }
            }

            // 4. Quick Actions (exactly 4, 2x2 balanced grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.Map,
                            label = stringResource(R.string.action_find_route),
                            onClick = onOpenMapTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_route")
                        )
                        QuickActionTile(
                            icon = Icons.Default.Explore,
                            label = stringResource(R.string.action_nearby_places),
                            onClick = onOpenExploreTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_nearby")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.ReportProblem,
                            label = stringResource(R.string.action_report_barrier),
                            onClick = { showReportPickerSheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_report")
                        )
                        QuickActionTile(
                            icon = Icons.Default.Bookmark,
                            label = stringResource(R.string.action_saved_places),
                            onClick = onOpenSavedTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_saved")
                        )
                    }
                }
            }

            // 5. Photo & Place Preview (max 3 cards) + "View All" to Explore
            if (featuredPlaces.isNotEmpty()) {
                item {
                    AccessPathSectionHeader(
                        title = stringResource(R.string.home_section_featured),
                        actionLabel = stringResource(R.string.action_view_all),
                        onActionClick = onOpenExploreTab
                    )
                }

                if (featuredColumns == 1) {
                    items(featuredPlaces, key = { "feat_${it.place.id}" }) { placeStats ->
                        HomePreviewPlaceCard(
                            placeStats = placeStats,
                            remotePhotos = venuePhotosByPlaceId[placeStats.place.id].orEmpty(),
                            distanceLabel = distanceLabelFor(placeStats),
                            onClick = { onPlaceSelected(placeStats.place.id) },
                            onToggleBookmark = { onToggleBookmark(placeStats.place.id) }
                        )
                    }
                } else {
                    items(featuredRows, key = { row -> row.joinToString("_") { it.place.id } }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(layoutSpec.gridSpacing)
                        ) {
                            rowItems.forEach { placeStats ->
                                HomePreviewPlaceCard(
                                    placeStats = placeStats,
                                    remotePhotos = venuePhotosByPlaceId[placeStats.place.id].orEmpty(),
                                    distanceLabel = distanceLabelFor(placeStats),
                                    onClick = { onPlaceSelected(placeStats.place.id) },
                                    onToggleBookmark = { onToggleBookmark(placeStats.place.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(featuredColumns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 6. Optional Recently Viewed carousel (hidden when empty)
            if (recentlyViewedPlaces.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_recently_viewed_section"),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        AccessPathSectionHeader(
                            title = stringResource(R.string.home_section_recent),
                            actionLabel = stringResource(R.string.action_view_all),
                            onActionClick = onOpenRecentlyViewed,
                            modifier = Modifier.testTag("home_recently_viewed_header")
                        )
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_recently_viewed_row"),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            items(recentlyViewedPlaces.take(6), key = { "home_recent_${it.place.id}" }) { recent ->
                                RecentlyViewedCard(
                                    placeStats = recent,
                                    remotePhotos = venuePhotosByPlaceId[recent.place.id].orEmpty(),
                                    distanceLabel = distanceLabelFor(recent),
                                    onClick = { onPlaceSelected(recent.place.id) },
                                    onToggleBookmark = { onToggleBookmark(recent.place.id) },
                                    cardTestTagPrefix = "home_recent_card",
                                    modifier = Modifier.width(260.dp)
                                )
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
            Text(
                text = "Select City",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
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
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("city_option_${city.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = city.regionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReportPickerSheet) {
        AccessPathBottomSheet(onDismissRequest = { showReportPickerSheet = false }) {
            Text(
                text = "Report a Barrier",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select a place to report an elevator outage, blocked ramp, or access alert.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(AppSpacing.md))
            allCityPlaces.take(6).forEach { stats ->
                Surface(
                    onClick = {
                        showReportPickerSheet = false
                        onPlaceSelected(stats.place.id)
                    },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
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
                            Text(
                                text = stats.place.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stats.place.neighborhood,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open ${stats.place.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomePreviewPlaceCard(
    placeStats: PlaceWithStats,
    remotePhotos: List<VenuePhoto> = emptyList(),
    distanceLabel: String?,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val place = placeStats.place
    val carouselPhotos = remember(place, remotePhotos) {
        place.resolveCarouselPhotos(remotePhotos)
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_preview_card_${place.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 automatic photo carousel with category & bookmark overlays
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
                    showArrows = false,
                    showCategoryBadge = false,
                    useThumbnails = true,
                    onPhotoClick = { onClick() },
                    onAddPhotoClick = onClick,
                    testTagPrefix = "home_carousel_${place.id}",
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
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
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_bookmark_${place.id}")
                    ) {
                        Icon(
                            imageVector = if (place.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (place.isBookmarked) "Remove ${place.name} from saved" else "Save ${place.name}",
                            tint = if (place.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(place.address.ifBlank { place.neighborhood })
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
                            text = String.format(Locale.US, "%.1f", placeStats.overallScore),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Accessibility status badge & compact supported feature icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    placeStats.canIVisit?.let { assessment ->
                        AccessPathStatusBadge(
                            status = assessment.status,
                            matchPercentage = assessment.matchPercentage
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        place.supportedTags.take(4).forEach { tag ->
                            Icon(
                                imageVector = tag.icon,
                                contentDescription = tag.shortName,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Action row: View Details + Directions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clickable(onClick = onClick)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "View Details",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable { launchWalkingDirections(context, place) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Directions,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Directions",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecommendedCompactCard(
    placeStats: PlaceWithStats,
    distanceLabel: String?,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(236.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = placeStats.place.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!distanceLabel.isNullOrBlank()) {
                    Text(
                        text = distanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = placeStats.place.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            placeStats.canIVisit?.let { assessment ->
                AccessPathStatusBadge(
                    status = assessment.status,
                    matchPercentage = assessment.matchPercentage
                )
            }
            Text(
                text = "${placeStats.place.neighborhood} • ${String.format(Locale.US, "%.1f", placeStats.overallScore)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccessibilityProfile
import com.example.model.PlaceWithStats
import com.example.model.SavedVisitPlan
import com.example.ui.auth.AuthSessionState
import com.example.ui.components.AccessPathScaffold
import com.example.ui.theme.AppElevation
import com.example.ui.theme.AppSpacing
import androidx.compose.foundation.layout.aspectRatio
import com.example.model.VenuePhoto
import com.example.model.resolveCarouselPhotos
import com.example.ui.components.VenueImageCarousel
import com.example.ui.theme.computeAdaptiveLayoutSpec
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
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
    onPlaceSelected: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onSaveVisitPlan: (placeId: String, dateLabel: String, notes: String) -> Unit,
    onToggleChecklistItem: (placeId: String, itemId: String) -> Unit,
    onAddChecklistItem: (placeId: String, label: String) -> Unit,
    onDeleteVisitPlan: (placeId: String) -> Unit,
    onExploreClick: () -> Unit,
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    modifier: Modifier = Modifier
) {
    var editingPlanPlace by remember { mutableStateOf<PlaceWithStats?>(null) }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("saved_screen")
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(maxWidth, LocalDensity.current.fontScale)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = layoutSpec.horizontalPadding,
                    end = layoutSpec.horizontalPadding,
                    top = AppSpacing.topBreathing,
                    bottom = innerPadding.calculateBottomPadding() + AppSpacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                // Header & Cloud Sync Status Banner
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved Venues & Visit Plans",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = "Bookmarked venues, comparisons (up to 3), and offline checklists.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when (authSession) {
                                is AuthSessionState.Authenticated -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                AuthSessionState.Guest -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    tint = if (authSession is AuthSessionState.Authenticated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when (authSession) {
                                        is AuthSessionState.Authenticated -> "Cloud Sync Active • Bookmarks & visit plans sync securely with Firestore"
                                        AuthSessionState.Guest -> "Guest Local Storage • Data stored on-device securely via SecureVault & Room"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (transientNotice != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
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

                // Recently Viewed Strip
                if (recentlyViewedPlaces.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Recently Viewed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(recentlyViewedPlaces, key = { "recent_${it.place.id}" }) { recent ->
                                    RecommendedCompactCard(
                                        placeStats = recent,
                                        distanceLabel = distanceLabelFor(recent),
                                        onClick = { onPlaceSelected(recent.place.id) }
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
                            onOpenVenue = onPlaceSelected
                        )
                    }
                }

                if (savedPlaces.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(AppSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No saved venues yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Save venues from Explore or Venue Details to compare options and build offline visit checklists.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onExploreClick,
                                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                                ) {
                                    Text("Explore Venues")
                                }
                            }
                        }
                    }
                } else {
                    items(savedPlaces, key = { it.place.id }) { placeStats ->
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
                            }
                        )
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
    onToggleChecklistItem: (String) -> Unit
) {
    val place = placeStats.place
    val score = placeStats.personalizedScore(userProfile)
    val carouselPhotos = remember(place, remotePhotos) { place.resolveCarouselPhotos(remotePhotos) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("saved_place_card_${place.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            VenueImageCarousel(
                photos = carouselPhotos,
                venueName = place.name,
                autoPlayIntervalMs = 3000L,
                showControls = true,
                useThumbnails = true,
                onPhotoClick = { onOpenDetails() },
                onAddPhotoClick = onOpenDetails,
                testTagPrefix = "saved_carousel_${place.id}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append("${place.neighborhood} • ${place.address}")
                            if (!distanceLabel.isNullOrBlank()) {
                                append(" • $distanceLabel")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", score)} ★ • ${placeStats.canIVisit?.status?.label ?: placeStats.personalizedBadgeLabel(userProfile)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (place.isBookmarked) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("saved_remove_bookmark_${place.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Remove ${place.name} from saved",
                            tint = Color(0xFFE11D48)
                        )
                    }
                }
            }

            placeStats.visitPlan?.let { plan ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                OutlinedButton(
                    onClick = onToggleCompare,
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
    onOpenVenue: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compare_venues_card"),
        shape = MaterialTheme.shapes.large,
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

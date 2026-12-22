package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlaceWithStats
import com.example.model.VenuePhoto
import com.example.ui.RecentlyViewedPlace
import com.example.ui.components.AccessPathPageHeader
import com.example.ui.components.AccessPathSearchBar
import com.example.ui.components.RecentlyViewedCard
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.computeAdaptiveLayoutSpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class RecentlyViewedDayGroup(
    val label: String,
    val items: List<RecentlyViewedPlace>
)

/**
 * Pure chronological grouping helper: Today / Yesterday / Earlier.
 * Sorted newest first inside each group.
 */
fun groupRecentlyViewedByDay(
    items: List<RecentlyViewedPlace>,
    nowMillis: Long = System.currentTimeMillis()
): List<RecentlyViewedDayGroup> {
    if (items.isEmpty()) return emptyList()

    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val startOfYesterday = Calendar.getInstance().apply {
        timeInMillis = startOfToday
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    val sorted = items.sortedByDescending { it.viewedAtMillis }
    val today = mutableListOf<RecentlyViewedPlace>()
    val yesterday = mutableListOf<RecentlyViewedPlace>()
    val earlier = mutableListOf<RecentlyViewedPlace>()

    for (item in sorted) {
        when {
            item.viewedAtMillis >= startOfToday -> today += item
            item.viewedAtMillis >= startOfYesterday -> yesterday += item
            else -> earlier += item
        }
    }

    return buildList {
        if (today.isNotEmpty()) add(RecentlyViewedDayGroup("Today", today))
        if (yesterday.isNotEmpty()) add(RecentlyViewedDayGroup("Yesterday", yesterday))
        if (earlier.isNotEmpty()) add(RecentlyViewedDayGroup("Earlier", earlier))
    }
}

fun formatViewedTimestamp(
    viewedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val diffMs = (nowMillis - viewedAtMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(viewedAtMillis))
    }
}

@Composable
fun RecentlyViewedScreen(
    history: List<RecentlyViewedPlace>,
    distanceLabelFor: (PlaceWithStats) -> String? = { null },
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    onBack: () -> Unit,
    onPlaceSelected: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDiscoverPlaces: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    val filteredHistory = remember(history, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) history
        else history.filter { item ->
            val p = item.placeStats.place
            p.name.contains(q, ignoreCase = true) ||
                p.category.contains(q, ignoreCase = true) ||
                p.neighborhood.contains(q, ignoreCase = true) ||
                p.address.contains(q, ignoreCase = true)
        }
    }

    val nowMillis = remember(history) { System.currentTimeMillis() }
    val grouped = remember(filteredHistory, nowMillis) {
        groupRecentlyViewedByDay(filteredHistory, nowMillis)
    }

    val safeTopAndHorizontal = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("recently_viewed_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeTopAndHorizontal),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = computeAdaptiveLayoutSpec(maxWidth, LocalDensity.current.fontScale)
            val horizontalPad = layoutSpec.horizontalPadding
            val bottomNavInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            Column(
                modifier = Modifier
                    .widthIn(max = layoutSpec.maxContentWidth)
                    .fillMaxSize()
            ) {
                AccessPathPageHeader(
                    title = stringResource(R.string.recent_header_title),
                    subtitle = if (history.isNotEmpty()) "${history.size} places viewed" else null,
                    horizontalPadding = horizontalPad,
                    topSpacing = AppSpacing.topBreathing,
                    bottomSpacing = AppSpacing.md,
                    titleTestTag = "recently_viewed_header_title",
                    onBack = onBack,
                    actions = {
                        if (history.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = stringResource(R.string.action_clear_history),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )

                if (history.isNotEmpty()) {
                    AccessPathSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.recent_search_placeholder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                            .padding(bottom = AppSpacing.md)
                            .testTag("recently_viewed_search_bar")
                    )
                }

                when {
                    history.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = AppSpacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recently_viewed_empty_state")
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
                                                imageVector = Icons.Default.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.recent_empty_title),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.recent_empty_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Button(
                                        onClick = onDiscoverPlaces,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .heightIn(min = AppSpacing.minTouchTarget)
                                            .testTag("discover_places_button")
                                    ) {
                                        Text(stringResource(R.string.action_discover_places))
                                    }
                                }
                            }
                        }
                    }

                    filteredHistory.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Text(
                                    text = "No matching venues",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "No recently viewed places match \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                                ) {
                                    Text("Clear Search")
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("recently_viewed_lazy_list"),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = AppSpacing.xs,
                                bottom = AppSpacing.xxl + bottomNavInset
                            ),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            grouped.forEach { group ->
                                item(key = "header_${group.label}") {
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = AppSpacing.sm, bottom = 2.dp)
                                            .semantics { heading() }
                                            .testTag("recent_group_${group.label.lowercase(Locale.US)}")
                                    )
                                }
                                items(
                                    items = group.items,
                                    key = { "history_${it.placeStats.place.id}" }
                                ) { entry ->
                                    RecentlyViewedCard(
                                        placeStats = entry.placeStats,
                                        remotePhotos = venuePhotosByPlaceId[entry.placeStats.place.id].orEmpty(),
                                        distanceLabel = distanceLabelFor(entry.placeStats),
                                        viewedTimeLabel = formatViewedTimestamp(entry.viewedAtMillis, nowMillis),
                                        onClick = { onPlaceSelected(entry.placeStats.place.id) },
                                        onToggleBookmark = { onToggleBookmark(entry.placeStats.place.id) },
                                        onRemove = { onRemoveEntry(entry.placeStats.place.id) },
                                        cardTestTagPrefix = "history_card",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Clear viewing history?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "This removes all recently viewed venues from your history on this account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(stringResource(R.string.action_clear_history))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

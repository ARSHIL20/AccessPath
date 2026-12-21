package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.PlaceWithStats
import com.example.model.SupportedCities
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.InteractiveVenuesMap
import com.example.ui.theme.AppSpacing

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
    modifier: Modifier = Modifier
) {
    if (isFullscreen) {
        BackHandler { onToggleFullscreen() }
        Box(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("fullscreen_map_container")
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
                onResetFilters = onResetFilters
            )
        }
        return
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("map_screen"),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeCity.shortName} Accessibility Map",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${places.size} venues • ${userProfile.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenListView,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("map_switch_to_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Explore")
                    }
                }
            }
        }
    ) { innerPadding ->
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}

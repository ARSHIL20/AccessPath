package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.AppContentWidth
import com.example.ui.theme.computeAdaptiveLayoutSpec
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppCity
import com.example.model.BarrierSeverity
import com.example.model.PlaceWithStats
import com.example.ui.components.AccessPathEmptyState
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.AccessPathTopBar
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ScoreChallengingContainer
import com.example.ui.theme.ScoreChallengingDarkContainer
import com.example.ui.theme.ScoreChallengingDarkText
import com.example.ui.theme.ScoreChallengingText
import com.example.ui.theme.ScoreModerateContainer
import com.example.ui.theme.ScoreModerateDarkContainer
import com.example.ui.theme.ScoreModerateDarkText
import com.example.ui.theme.ScoreModerateText
import com.example.ui.theme.StatusUnknownContainer
import com.example.ui.theme.StatusUnknownDarkContainer
import com.example.ui.theme.StatusUnknownDarkText
import com.example.ui.theme.StatusUnknownText

/**
 * Dedicated Notifications / Accessibility Alerts screen displaying active community barrier
 * reports with icon+text severity indicators (WCAG 2.2 AA).
 */
@Composable
fun NotificationsScreen(
    allCityPlaces: List<PlaceWithStats>,
    selectedCity: AppCity,
    onPlaceSelected: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val isDark = LocalIsDarkTheme.current

    val activeAlerts = remember(allCityPlaces) {
        allCityPlaces.flatMap { stats ->
            stats.activeBarriers.map { barrier -> stats.place to barrier }
        }.sortedByDescending { it.second.reportedAtMillis }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("notifications_screen"),
        topBar = {
            AccessPathTopBar(
                title = "Alerts",
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppContentWidth.readableMax),
                contentPadding = PaddingValues(
                    start = layoutSpec.horizontalPadding,
                    top = AppSpacing.lg,
                    end = layoutSpec.horizontalPadding,
                    bottom = AppSpacing.lg + navBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
            item {
                Text(
                    text = "${activeAlerts.size} active accessibility alerts in ${selectedCity.shortName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activeAlerts.isEmpty()) {
                item {
                    AccessPathEmptyState(
                        title = "No active barrier alerts",
                        description = "All tracked entrances, elevators, and facilities in ${selectedCity.shortName} currently have no open barrier reports.",
                        icon = Icons.Default.CheckCircle
                    )
                }
            } else {
                items(activeAlerts, key = { (_, barrier) -> barrier.id }) { (place, barrier) ->
                    val (bg, fg, icon) = when (barrier.severity) {
                        BarrierSeverity.CRITICAL -> Triple(
                            if (isDark) ScoreChallengingDarkContainer else ScoreChallengingContainer,
                            if (isDark) ScoreChallengingDarkText else ScoreChallengingText,
                            Icons.Default.ErrorOutline
                        )
                        BarrierSeverity.MODERATE -> Triple(
                            if (isDark) ScoreModerateDarkContainer else ScoreModerateContainer,
                            if (isDark) ScoreModerateDarkText else ScoreModerateText,
                            Icons.Default.WarningAmber
                        )
                        BarrierSeverity.LOW -> Triple(
                            if (isDark) StatusUnknownDarkContainer else StatusUnknownContainer,
                            if (isDark) StatusUnknownDarkText else StatusUnknownText,
                            Icons.Default.Info
                        )
                    }

                    Card(
                        onClick = { onPlaceSelected(place.id) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alert_card_${barrier.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = barrier.severity.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = fg
                                        )
                                    }
                                }
                                Text(
                                    text = "${barrier.stage.title} • ${barrier.timestampLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = barrier.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (barrier.severity == BarrierSeverity.CRITICAL && isDark) ErrorDark else MaterialTheme.colorScheme.onSurface
                            )
                            if (barrier.description.isNotBlank()) {
                                Text(
                                    text = barrier.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "View venue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

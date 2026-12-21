package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BarrierReport
import com.example.model.BarrierReportStatus
import com.example.model.BarrierSeverity
import com.example.model.CanIVisitAssessment
import com.example.model.ConfidenceLevel
import com.example.model.FeatureAvailability
import com.example.model.JourneyStageInfo
import com.example.model.JourneyStageType
import com.example.model.RequirementAssessment
import com.example.model.SuitabilityStatus
import com.example.ui.theme.AppElevation
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NeonGreenPrimary
import com.example.ui.theme.ScoreChallenging
import com.example.ui.theme.ScoreChallengingContainer
import com.example.ui.theme.ScoreChallengingDarkContainer
import com.example.ui.theme.ScoreChallengingDarkText
import com.example.ui.theme.ScoreChallengingText
import com.example.ui.theme.ScoreExcellent
import com.example.ui.theme.ScoreExcellentContainer
import com.example.ui.theme.ScoreExcellentDarkContainer
import com.example.ui.theme.ScoreExcellentDarkText
import com.example.ui.theme.ScoreExcellentText
import com.example.ui.theme.ScoreModerate
import com.example.ui.theme.ScoreModerateContainer
import com.example.ui.theme.ScoreModerateDarkContainer
import com.example.ui.theme.ScoreModerateDarkText
import com.example.ui.theme.ScoreModerateText
import com.example.ui.theme.StatusUnknown
import com.example.ui.theme.StatusUnknownContainer
import com.example.ui.theme.StatusUnknownDarkContainer
import com.example.ui.theme.StatusUnknownDarkText
import com.example.ui.theme.StatusUnknownText
import com.example.ui.theme.WarningDark

private data class StatusPalette(
    val container: Color,
    val content: Color,
    val iconColor: Color,
    val icon: ImageVector
)

@Composable
private fun paletteForSuitability(status: SuitabilityStatus): StatusPalette {
    val isDark = LocalIsDarkTheme.current
    return when (status) {
        SuitabilityStatus.SUITABLE -> StatusPalette(
            container = if (isDark) ScoreExcellentDarkContainer else ScoreExcellentContainer,
            content = if (isDark) ScoreExcellentDarkText else ScoreExcellentText,
            iconColor = if (isDark) NeonGreenPrimary else ScoreExcellent,
            icon = Icons.Default.CheckCircle
        )
        SuitabilityStatus.PARTIALLY_SUITABLE -> StatusPalette(
            container = if (isDark) ScoreModerateDarkContainer else ScoreModerateContainer,
            content = if (isDark) ScoreModerateDarkText else ScoreModerateText,
            iconColor = if (isDark) WarningDark else ScoreModerate,
            icon = Icons.Default.Warning
        )
        SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS -> StatusPalette(
            container = if (isDark) ScoreChallengingDarkContainer else ScoreChallengingContainer,
            content = if (isDark) ScoreChallengingDarkText else ScoreChallengingText,
            iconColor = if (isDark) ErrorDark else ScoreChallenging,
            icon = Icons.Default.Cancel
        )
        SuitabilityStatus.INSUFFICIENT_INFO -> StatusPalette(
            container = if (isDark) StatusUnknownDarkContainer else StatusUnknownContainer,
            content = if (isDark) StatusUnknownDarkText else StatusUnknownText,
            iconColor = if (isDark) StatusUnknownDarkText else StatusUnknown,
            icon = Icons.AutoMirrored.Filled.HelpOutline
        )
    }
}

@Composable
private fun paletteForAvailability(availability: FeatureAvailability): StatusPalette {
    val isDark = LocalIsDarkTheme.current
    return when (availability) {
        FeatureAvailability.AVAILABLE -> StatusPalette(
            container = if (isDark) ScoreExcellentDarkContainer else ScoreExcellentContainer,
            content = if (isDark) ScoreExcellentDarkText else ScoreExcellentText,
            iconColor = if (isDark) NeonGreenPrimary else ScoreExcellent,
            icon = Icons.Default.CheckCircle
        )
        FeatureAvailability.UNAVAILABLE -> StatusPalette(
            container = if (isDark) ScoreChallengingDarkContainer else ScoreChallengingContainer,
            content = if (isDark) ScoreChallengingDarkText else ScoreChallengingText,
            iconColor = if (isDark) ErrorDark else ScoreChallenging,
            icon = Icons.Default.Cancel
        )
        FeatureAvailability.TEMPORARILY_UNAVAILABLE -> StatusPalette(
            container = if (isDark) ScoreModerateDarkContainer else ScoreModerateContainer,
            content = if (isDark) ScoreModerateDarkText else ScoreModerateText,
            iconColor = if (isDark) WarningDark else ScoreModerate,
            icon = Icons.Default.Schedule
        )
        FeatureAvailability.UNKNOWN -> StatusPalette(
            container = if (isDark) StatusUnknownDarkContainer else StatusUnknownContainer,
            content = if (isDark) StatusUnknownDarkText else StatusUnknownText,
            iconColor = if (isDark) StatusUnknownDarkText else StatusUnknown,
            icon = Icons.AutoMirrored.Filled.HelpOutline
        )
        FeatureAvailability.NOT_APPLICABLE -> StatusPalette(
            container = if (isDark) StatusUnknownDarkContainer else StatusUnknownContainer,
            content = if (isDark) StatusUnknownDarkText else StatusUnknownText,
            iconColor = if (isDark) StatusUnknownDarkText else StatusUnknown,
            icon = Icons.Default.RemoveCircleOutline
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CanIVisitCard(
    assessment: CanIVisitAssessment,
    passportName: String,
    smartAlternatives: List<com.example.model.SmartAlternative> = emptyList(),
    onOpenAlternativePlace: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = paletteForSuitability(assessment.status)
    var showAllChecks by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("can_i_visit_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, palette.iconColor.copy(alpha = 0.35f)),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AccessMatch (Can I Visit?)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${assessment.evidenceCoveragePercent}% evidence • ${assessment.freshnessLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                ConfidenceChip(level = assessment.confidenceLevel)
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = palette.container,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(AppSpacing.md),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    Icon(
                        imageVector = palette.icon,
                        contentDescription = assessment.status.label,
                        tint = palette.iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = assessment.status.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.content,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("can_i_visit_status_text")
                            )
                            assessment.matchPercentage?.let { pct ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.iconColor.copy(alpha = 0.16f),
                                    modifier = Modifier.testTag("access_match_percentage_badge")
                                ) {
                                    Text(
                                        text = "$pct% Match",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.content,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Profile: $passportName • ${assessment.headline}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.content
                        )
                        Text(
                            text = assessment.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.content
                        )
                    }
                }
            }

            if (assessment.essentialChecks.isNotEmpty()) {
                Text(
                    text = "Essential Requirements",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    assessment.essentialChecks.forEach { check ->
                        RequirementCheckRow(check = check)
                    }
                }
            }

            if (assessment.preferredChecks.isNotEmpty()) {
                val visiblePreferred = if (showAllChecks || assessment.preferredChecks.size <= 2) {
                    assessment.preferredChecks
                } else {
                    assessment.preferredChecks.take(2)
                }
                Text(
                    text = "Preferred Options",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    visiblePreferred.forEach { check ->
                        RequirementCheckRow(check = check)
                    }
                }
                if (assessment.preferredChecks.size > 2) {
                    TextButton(
                        onClick = { showAllChecks = !showAllChecks },
                        modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                    ) {
                        Text(
                            text = if (showAllChecks) "Show fewer preferred options"
                            else "Show all ${assessment.preferredChecks.size} preferred options"
                        )
                    }
                }
            }

            if (smartAlternatives.isNotEmpty()) {
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_alternatives_section"),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = "Smart Accessible Alternatives Nearby",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    smartAlternatives.forEach { alt ->
                        Surface(
                            onClick = { onOpenAlternativePlace(alt.placeStats.place.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_alternative_${alt.placeStats.place.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = alt.placeStats.place.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    alt.placeStats.canIVisit?.matchPercentage?.let { pct ->
                                        Text(
                                            text = "$pct% Match",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = alt.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequirementCheckRow(check: RequirementAssessment) {
    val palette = paletteForAvailability(check.availability)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Icon(
                imageVector = palette.icon,
                contentDescription = check.availability.label,
                tint = palette.iconColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = check.requirement.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.container
                    ) {
                        Text(
                            text = check.availability.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.content,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = check.evidence,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ConfidenceChip(level: ConfidenceLevel, modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val (bg, fg) = when (level) {
        ConfidenceLevel.HIGH -> if (isDark) ScoreExcellentDarkContainer to ScoreExcellentDarkText else ScoreExcellentContainer to ScoreExcellentText
        ConfidenceLevel.MODERATE -> if (isDark) ScoreModerateDarkContainer to ScoreModerateDarkText else ScoreModerateContainer to ScoreModerateText
        ConfidenceLevel.LOW -> if (isDark) StatusUnknownDarkContainer to StatusUnknownDarkText else StatusUnknownContainer to StatusUnknownText
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = level.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveBarriersCard(
    barriers: List<BarrierReport>,
    onReportClick: () -> Unit,
    onConfirmBarrier: (String) -> Unit,
    onResolveBarrier: (String) -> Unit,
    onDisputeBarrier: (String) -> Unit,
    onModerateBarrier: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleBarriers = barriers.filter {
        it.status != BarrierReportStatus.MODERATED_HIDDEN &&
            it.status != BarrierReportStatus.EXPIRED
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_barriers_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Current Accessibility Alerts",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Temporary lift outages, blocked ramps, or entrance changes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                OutlinedButton(
                    onClick = onReportClick,
                    modifier = Modifier
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("open_report_barrier_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAlert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report")
                }
            }

            if (visibleBarriers.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(AppSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ScoreExcellent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "No temporary barriers reported. Tap Report if an elevator or route is blocked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                visibleBarriers.forEach { report ->
                    BarrierReportItem(
                        report = report,
                        onConfirm = { onConfirmBarrier(report.id) },
                        onResolve = { onResolveBarrier(report.id) },
                        onDispute = { onDisputeBarrier(report.id) },
                        onModerate = { onModerateBarrier(report.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarrierReportItem(
    report: BarrierReport,
    onConfirm: () -> Unit,
    onResolve: () -> Unit,
    onDispute: () -> Unit,
    onModerate: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val (bg, fg) = when (report.status) {
        BarrierReportStatus.RESOLVED -> if (isDark) ScoreExcellentDarkContainer to ScoreExcellentDarkText else ScoreExcellentContainer to ScoreExcellentText
        BarrierReportStatus.DISPUTED -> if (isDark) ScoreModerateDarkContainer to ScoreModerateDarkText else ScoreModerateContainer to ScoreModerateText
        else -> when (report.severity) {
            BarrierSeverity.CRITICAL -> if (isDark) ScoreChallengingDarkContainer to ScoreChallengingDarkText else ScoreChallengingContainer to ScoreChallengingText
            BarrierSeverity.MODERATE -> if (isDark) ScoreModerateDarkContainer to ScoreModerateDarkText else ScoreModerateContainer to ScoreModerateText
            BarrierSeverity.LOW -> if (isDark) StatusUnknownDarkContainer to StatusUnknownDarkText else StatusUnknownContainer to StatusUnknownText
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("barrier_report_${report.id}")
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = fg.copy(alpha = 0.14f)) {
                    Text(
                        text = report.severity.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = "${report.stage.title} • ${report.status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (report.isSampleData) {
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = "Sample Data",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = report.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = report.description,
                style = MaterialTheme.typography.bodyMedium,
                color = fg
            )
            Text(
                text = "${report.timestampLabel} • ${report.confirmationsCount} confirmed • ${report.disputesCount} disputed",
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.85f)
            )

            if (report.isCurrentlyOpen) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    TextButton(
                        onClick = onConfirm,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("confirm_barrier_${report.id}")
                    ) {
                        Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Still Present")
                    }
                    TextButton(
                        onClick = onResolve,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("resolve_barrier_${report.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resolved")
                    }
                    TextButton(
                        onClick = onDispute,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("dispute_barrier_${report.id}")
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dispute")
                    }
                    TextButton(
                        onClick = onModerate,
                        modifier = Modifier
                            .heightIn(min = AppSpacing.minTouchTarget)
                            .testTag("moderate_barrier_${report.id}")
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hide")
                    }
                }
            }
        }
    }
}

@Composable
fun AccessibilityJourneyCard(
    stages: List<JourneyStageInfo>,
    confidenceLevel: ConfidenceLevel,
    confidenceReason: String,
    isSampleData: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("accessibility_journey_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "End-to-End Accessibility Journey",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = confidenceReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text(if (expanded) "Collapse" else "Expand")
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                ConfidenceChip(level = confidenceLevel)
                if (isSampleData) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Pre-seeded Sample Data",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (expanded) {
                val orderedStages = JourneyStageType.entries.map { stageType ->
                    stages.find { it.stage == stageType } ?: JourneyStageInfo(
                        stage = stageType,
                        availability = FeatureAvailability.UNKNOWN,
                        evidence = "No stage evidence recorded yet.",
                        lastUpdatedLabel = "Not documented",
                        isSampleData = isSampleData
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    orderedStages.forEach { info ->
                        val palette = paletteForAvailability(info.availability)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journey_stage_${info.stage.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(AppSpacing.md),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                            ) {
                                Icon(
                                    imageVector = palette.icon,
                                    contentDescription = info.availability.label,
                                    tint = palette.iconColor,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${info.stage.stepOrder}. ${info.stage.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(AppSpacing.sm))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.container
                                        ) {
                                            Text(
                                                text = info.availability.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.content,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = info.evidence,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (!info.knownBarriers.isNullOrBlank()) {
                                        Text(
                                            text = "Known barrier: ${info.knownBarriers}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ScoreChallenging
                                        )
                                    }

                                    Text(
                                        text = info.lastUpdatedLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportBarrierSheet(
    placeName: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (
        stage: JourneyStageType,
        title: String,
        description: String,
        severity: BarrierSeverity,
        durationHours: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStage by remember { mutableStateOf(JourneyStageType.INTERNAL_MOVEMENT) }
    var selectedSeverity by remember { mutableStateOf(BarrierSeverity.CRITICAL) }
    var durationHours by remember { mutableIntStateOf(48) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.testTag("report_barrier_sheet"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .verticalScroll(rememberScrollState())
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
                        text = "Report Temporary Barrier",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = placeName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(AppSpacing.minTouchTarget)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close barrier form")
                }
            }

            Text(
                text = "Affected Journey Stage",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                JourneyStageType.entries.forEach { stage ->
                    FilterChip(
                        selected = stage == selectedStage,
                        onClick = { selectedStage = stage },
                        label = { Text(stage.title) }
                    )
                }
            }

            Text(
                text = "Barrier Severity",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                BarrierSeverity.entries.forEach { severity ->
                    FilterChip(
                        selected = severity == selectedSeverity,
                        onClick = { selectedSeverity = severity },
                        label = { Text(severity.label) }
                    )
                }
            }

            Text(
                text = "Expected Expiry Window",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                listOf(12 to "12 hours", 24 to "24 hours", 48 to "48 hours", 168 to "7 days").forEach { (hrs, label) ->
                    FilterChip(
                        selected = durationHours == hrs,
                        onClick = { durationHours = hrs },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                label = { Text("Barrier Summary *") },
                placeholder = { Text("e.g. Main lobby lift out of service") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("barrier_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Observed Details & Workaround") },
                placeholder = { Text("Describe affected door/lift or alternate step-free path...") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("barrier_description_input")
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider()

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
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.trim().length < 4) {
                            errorMessage = "Please enter a brief description of the barrier."
                            return@Button
                        }
                        onSubmit(selectedStage, title, description, selectedSeverity, durationHours)
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("submit_barrier_button")
                ) {
                    Text(if (isSubmitting) "Posting..." else "Post Alert")
                }
            }
        }
    }
}

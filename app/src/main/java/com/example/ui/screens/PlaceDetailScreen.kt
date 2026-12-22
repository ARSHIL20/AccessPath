package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AccessibilityCategory
import com.example.model.AccessibilityProfile
import com.example.model.BarrierSeverity
import com.example.model.CanIVisitAssessment
import com.example.model.JourneyStageType
import com.example.model.PlaceWithStats
import com.example.model.SmartAlternative
import com.example.model.SuitabilityStatus
import com.example.model.resolveImagesList
import com.example.ui.components.AccessPathScaffold
import com.example.ui.components.AccessibilityJourneyCard
import com.example.ui.components.AccessibilityScoreBadge
import com.example.ui.components.ActiveBarriersCard
import com.example.ui.components.AiSummaryCard
import com.example.ui.components.CanIVisitCard
import com.example.ui.components.ReportBarrierSheet
import com.example.ui.components.ReviewCard
import com.example.ui.components.ReviewSubmissionSheet
import com.example.ui.components.launchWalkingDirections
import com.example.ui.theme.AppElevation
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.ScoreChallenging
import com.example.ui.theme.ScoreExcellent
import com.example.ui.theme.ScoreGood
import androidx.compose.material.icons.outlined.AddAPhoto
import com.example.model.PendingPhotoUpload
import com.example.model.VenuePhoto
import com.example.model.resolveCarouselPhotos
import com.example.ui.components.AddPhotosSheet
import com.example.ui.components.VenueImageCarousel
import com.example.ui.theme.ScoreModerate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaceDetailScreen(
    placeStats: PlaceWithStats,
    initialProfile: AccessibilityProfile = AccessibilityProfile.GENERAL,
    activePassportName: String = initialProfile.title,
    distanceLabel: String? = null,
    smartAlternatives: List<SmartAlternative> = emptyList(),
    isCompared: Boolean = false,
    isAiLoading: Boolean,
    aiErrorMessage: String? = null,
    isSubmittingReview: Boolean = false,
    isSubmittingBarrier: Boolean = false,
    transientNotice: String? = null,
    onDismissNotice: () -> Unit = {},
    onBackClicked: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleCompare: () -> Unit = {},
    onGenerateAiSummary: () -> Unit,
    onViewOnMap: () -> Unit,
    onOpenPhotoGallery: (Int) -> Unit = {},
    onOpenAlternativePlace: (String) -> Unit = {},
    onQuickStepCheck: (Boolean?) -> Unit = {},
    onSubmitReview: (
        authorName: String,
        authorRole: String,
        stepFreeRating: Int,
        liftsRating: Int,
        washroomsRating: Int,
        seatingRating: Int,
        wayfindingRating: Int,
        comment: String
    ) -> Unit,
    onHelpfulReviewClicked: (String) -> Unit,
    onReportBarrier: (
        stage: JourneyStageType,
        title: String,
        description: String,
        severity: BarrierSeverity,
        durationHours: Int
    ) -> Unit = { _, _, _, _, _ -> },
    onConfirmBarrier: (String) -> Unit = {},
    onResolveBarrier: (String) -> Unit = {},
    onDisputeBarrier: (String) -> Unit = {},
    onModerateBarrier: (String) -> Unit = {},
    onSaveVisitPlan: (dateLabel: String, notes: String) -> Unit = { _, _ -> },
    onAddChecklistItem: (String) -> Unit = {},
    onToggleChecklistItem: (String) -> Unit = {},
    onDeleteVisitPlan: () -> Unit = {},
    remotePhotos: List<VenuePhoto> = emptyList(),
    addPhotosDrafts: List<PendingPhotoUpload> = emptyList(),
    isUploadingPhotos: Boolean = false,
    photoUploadMessage: String? = null,
    onAddPhotosDraftsChange: (List<PendingPhotoUpload>) -> Unit = {},
    onUploadAddPhotos: () -> Unit = {},
    onRetryAddPhoto: (String) -> Unit = {},
    onCancelAddPhoto: (String) -> Unit = {},
    onClearAddPhotosDrafts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClicked() }

    val context = LocalContext.current
    var selectedProfile by remember(initialProfile) { mutableStateOf(initialProfile) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var showBarrierSheet by remember { mutableStateOf(false) }
    var showVisitPlanSheet by remember { mutableStateOf(false) }
    var showAddPhotosSheet by remember { mutableStateOf(false) }
    var selectedReviewFilter by remember { mutableStateOf("All") }
    var showAllAmenities by remember { mutableStateOf(false) }
    var quickStepSubmitted by remember(placeStats.place.id) { mutableStateOf(false) }

    val place = placeStats.place
    val carouselPhotos = remember(place, remotePhotos) { place.resolveCarouselPhotos(remotePhotos) }

    val personalizedScore = placeStats.personalizedScore(selectedProfile)
    val personalizedBadgeLabel = placeStats.personalizedBadgeLabel(selectedProfile)
    val personalizedScoreLevel = placeStats.personalizedScoreLevel(selectedProfile)
    val insightLine = placeStats.personalizedInsight(selectedProfile)

    val filteredReviews = remember(placeStats.reviews, selectedReviewFilter) {
        when (selectedReviewFilter) {
            "Wheelchair" -> placeStats.reviews.filter { it.authorRole.contains("Wheelchair", ignoreCase = true) }
            "Seniors" -> placeStats.reviews.filter { it.authorRole.contains("Senior", ignoreCase = true) }
            "Sensory / Vision" -> placeStats.reviews.filter {
                it.authorRole.contains("Vision", ignoreCase = true) ||
                    it.authorRole.contains("Hearing", ignoreCase = true) ||
                    it.authorRole.contains("Deaf", ignoreCase = true) ||
                    it.authorRole.contains("Sensory", ignoreCase = true)
            }
            "Highest" -> placeStats.reviews.sortedByDescending { it.overallRating }
            else -> placeStats.reviews
        }
    }

    val assessment = placeStats.canIVisit ?: CanIVisitAssessment(
        status = SuitabilityStatus.INSUFFICIENT_INFO,
        headline = "Inspect stage evidence before visiting",
        explanation = "Detailed requirement evaluation is available when an Accessibility Passport profile is active.",
        essentialChecks = emptyList(),
        preferredChecks = emptyList(),
        activeAlertsCount = placeStats.activeBarriers.size,
        confidenceLevel = placeStats.confidenceLevel,
        confidenceReason = placeStats.confidenceLevel.description
    )

    fun shareVenueSummary() {
        val shareText = buildString {
            append("${place.name} (${place.category}) — ${place.address}\n")
            append("Community Score: ${String.format(Locale.US, "%.1f", placeStats.overallScore)}/5\n")
            append("AccessMatch ($activePassportName): ${assessment.status.label}\n")
            append("Shared via AccessPath")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Accessibility Info: ${place.name}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share venue accessibility"))
        }
    }

    AccessPathScaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("place_detail_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClicked,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = ::shareVenueSummary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share venue details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (place.isBookmarked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (place.isBookmarked) "Remove from Saved" else "Save venue",
                            tint = if (place.isBookmarked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = AppElevation.floating,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_action_bar")
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
                    val useStacked = isLargeFont || maxWidth < 400.dp
                    Box(
                        modifier = Modifier
                            .widthIn(max = com.example.ui.theme.AppContentWidth.readableMax)
                            .fillMaxWidth()
                    ) {
                    if (useStacked) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = onViewOnMap,
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_view_on_map_button")
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("View on Map")
                            }
                            OutlinedButton(
                                onClick = { launchWalkingDirections(context, place) },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_directions_button")
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Directions")
                            }
                            OutlinedButton(
                                onClick = { showVisitPlanSheet = true },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_plan_visit_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (placeStats.visitPlan != null) "Edit Plan" else "Plan Visit")
                            }
                            Button(
                                onClick = { showReviewSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("open_write_review_button")
                            ) {
                                Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rate Venue")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onViewOnMap,
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_view_on_map_button")
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("View on Map", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { launchWalkingDirections(context, place) },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_directions_button")
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Directions", maxLines = 1)
                            }
                            Button(
                                onClick = { showReviewSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("open_write_review_button")
                            ) {
                                Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rate Venue", maxLines = 1)
                            }
                        }
                    }
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val detailLayoutSpec = com.example.ui.theme.computeAdaptiveLayoutSpec(
                availableWidthDp = maxWidth,
                fontScale = LocalDensity.current.fontScale
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = com.example.ui.theme.AppContentWidth.readableMax)
                    .testTag("detail_scroll_column"),
                contentPadding = PaddingValues(
                    horizontal = detailLayoutSpec.horizontalPadding,
                    vertical = AppSpacing.lg
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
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
                                Icon(Icons.Default.Close, contentDescription = "Dismiss notice")
                            }
                        }
                    }
                }
            }

            // 1. Smart automatic venue photo carousel + Add Photos button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_photo_gallery"),
                        shape = MaterialTheme.shapes.large,
                        elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                    ) {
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
                                showArrows = true,
                                showCategoryBadge = true,
                                useThumbnails = false,
                                onPhotoClick = { idx -> onOpenPhotoGallery(idx) },
                                onAddPhotoClick = { showAddPhotosSheet = true },
                                testTagPrefix = "detail_carousel",
                                prevArrowTestTag = "detail_prev_photo",
                                nextArrowTestTag = "detail_next_photo",
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(AppSpacing.md)
                            ) {
                                Text(
                                    text = place.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showAddPhotosSheet = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = AppSpacing.minTouchTarget)
                                .testTag("detail_add_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Photos", color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (carouselPhotos.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onOpenPhotoGallery(0) },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_open_gallery_button")
                            ) {
                                Text("View All (${carouselPhotos.size})")
                            }
                        }
                    }
                }
            }

            // 2. Venue name, address, distance, hours & Compare
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_header_info"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = buildString {
                                    append("${place.address}, ${place.neighborhood}")
                                    if (!distanceLabel.isNullOrBlank()) {
                                        append(" • $distanceLabel")
                                    }
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = place.openingHours,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            if (place.isSampleData) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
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
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onToggleCompare,
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_compare_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isCompared) "In Compare List" else "Add to Compare")
                            }
                            OutlinedButton(
                                onClick = { showVisitPlanSheet = true },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("detail_inline_plan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.EventNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (placeStats.visitPlan != null) "Edit Visit Plan" else "Plan Visit")
                            }
                        }
                    }
                }
            }

            // 3. Personalized accessibility score
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_personalized_score_card"),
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
                        Text(
                            text = "Personalized Accessibility Score",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            AccessibilityProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = profile == selectedProfile,
                                    onClick = { selectedProfile = profile },
                                    label = { Text(profile.shortName) },
                                    modifier = Modifier.testTag("detail_profile_chip_${profile.id}")
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    AccessibilityScoreBadge(
                                        score = personalizedScore,
                                        label = personalizedBadgeLabel,
                                        scoreLevel = personalizedScoreLevel,
                                        isLarge = true
                                    )
                                    Spacer(modifier = Modifier.width(AppSpacing.md))
                                    Text(
                                        text = "Based on ${placeStats.reviewCount} reviews",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = insightLine,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Category Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CategoryScoreBar(AccessibilityCategory.STEP_FREE, placeStats.stepFreeScore)
                        CategoryScoreBar(AccessibilityCategory.LIFTS, placeStats.liftsScore)
                        CategoryScoreBar(AccessibilityCategory.ACCESSIBLE_WASHROOMS, placeStats.washroomsScore)
                        CategoryScoreBar(AccessibilityCategory.SEATING, placeStats.seatingScore)
                        CategoryScoreBar(AccessibilityCategory.WAYFINDING, placeStats.wayfindingScore)
                    }
                }
            }

            // 4. AccessMatch (Can I Visit?) + Smart Alternatives
            item {
                CanIVisitCard(
                    assessment = assessment,
                    passportName = activePassportName,
                    smartAlternatives = smartAlternatives,
                    onOpenAlternativePlace = onOpenAlternativePlace
                )
            }

            // 5. Current accessibility alerts
            item {
                ActiveBarriersCard(
                    barriers = placeStats.barrierReports,
                    onReportClick = { showBarrierSheet = true },
                    onConfirmBarrier = onConfirmBarrier,
                    onResolveBarrier = onResolveBarrier,
                    onDisputeBarrier = onDisputeBarrier,
                    onModerateBarrier = onModerateBarrier
                )
            }

            // 6. End-to-end accessibility journey
            item {
                AccessibilityJourneyCard(
                    stages = place.journeyStages,
                    confidenceLevel = placeStats.confidenceLevel,
                    confidenceReason = placeStats.confidenceLevel.description,
                    isSampleData = place.isSampleData
                )
            }

            // 7. Before You Go checklist summary
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("before_you_go_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.card)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Before You Go",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() }
                            )
                            TextButton(onClick = { showVisitPlanSheet = true }) {
                                Text(if (placeStats.visitPlan != null) "Manage Plan" else "Create Checklist")
                            }
                        }
                        val prepTip = buildString {
                            append("Arrival route: ")
                            append(
                                place.journeyStages.firstOrNull { it.stage == JourneyStageType.ENTRANCE }?.evidence
                                    ?: "Verify main entrance threshold on arrival."
                            )
                        }
                        Text(
                            text = prepTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        placeStats.activeBarriers.firstOrNull()?.let { activeBarrier ->
                            Text(
                                text = "Active alert to prepare for: ${activeBarrier.title} (${activeBarrier.stage.title}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = ScoreChallenging,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 8. Consolidated facilities, sensory & amenities
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_facilities_card"),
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
                        Text(
                            text = "Facilities, Sensory & Amenities",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )

                        Text(
                            text = place.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider()

                        Text(
                            text = "Facility Features",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            AccessibilityCategory.entries.forEach { category ->
                                val isSupported = place.supportedTags.contains(category)
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isSupported) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = category.icon,
                                            contentDescription = null,
                                            tint = if (isSupported) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${category.shortName}: ${if (isSupported) "Supported" else "Not confirmed"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSupported) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        place.sensoryDetails?.let { sensory ->
                            HorizontalDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Sensory Environment",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(AppSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                                ) {
                                    Text(
                                        text = "Noise: ${sensory.noiseLevel} • Lighting: ${sensory.lightingCondition}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Crowding: ${sensory.crowdingLevel} • Quiet space: ${
                                            when (sensory.quietSpaceAvailable) {
                                                true -> "Available"
                                                false -> "Not available"
                                                null -> "Unknown"
                                            }
                                        }",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = sensory.sensoryNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Verified Amenities",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val displayedAmenities = if (showAllAmenities || place.amenityDetails.size <= 3) {
                            place.amenityDetails
                        } else {
                            place.amenityDetails.take(3)
                        }
                        displayedAmenities.forEach { amenity ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp)
                                )
                                Text(
                                    text = amenity,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (place.amenityDetails.size > 3) {
                            TextButton(
                                onClick = { showAllAmenities = !showAllAmenities },
                                modifier = Modifier
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("toggle_amenities_expand")
                            ) {
                                Text(
                                    if (showAllAmenities) "Show fewer amenities"
                                    else "Show all ${place.amenityDetails.size} amenities"
                                )
                            }
                        }
                    }
                }
            }

            // 9. Quick Community Contribution (Phase 10)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_step_check_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Quick Community Check",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Does this entrance have steps?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    quickStepSubmitted = true
                                    onQuickStepCheck(false)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("quick_step_no")
                            ) {
                                Text("No (Step-free)")
                            }
                            OutlinedButton(
                                onClick = {
                                    quickStepSubmitted = true
                                    onQuickStepCheck(true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("quick_step_yes")
                            ) {
                                Text("Yes")
                            }
                            OutlinedButton(
                                onClick = {
                                    quickStepSubmitted = true
                                    onQuickStepCheck(null)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("quick_step_unsure")
                            ) {
                                Text("Not sure")
                            }
                        }
                        if (quickStepSubmitted) {
                            Text(
                                text = "Thank you for helping keep entrance data fresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 10. AI accessibility summary
            item {
                AiSummaryCard(
                    aiSummary = placeStats.aiSummary,
                    isLoading = isAiLoading,
                    errorMessage = aiErrorMessage,
                    onGenerateClicked = onGenerateAiSummary,
                    onRetryClicked = onGenerateAiSummary,
                    reviewCount = placeStats.reviews.size
                )
            }

            // 11. Community reviews
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_reviews_section"),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = "Community Reviews (${placeStats.reviews.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        listOf("All", "Wheelchair", "Seniors", "Sensory / Vision", "Highest").forEach { filterLabel ->
                            FilterChip(
                                selected = selectedReviewFilter == filterLabel,
                                onClick = { selectedReviewFilter = filterLabel },
                                label = { Text(filterLabel) }
                            )
                        }
                    }
                }
            }

            if (filteredReviews.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Text(
                                text = "No reviews under '$selectedReviewFilter'",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Share a perspective review using Rate Venue below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredReviews, key = { it.id }) { review ->
                    ReviewCard(
                        review = review,
                        onHelpfulClicked = { onHelpfulReviewClicked(review.id) }
                    )
                }
            }
            }
        }
    }

    if (showReviewSheet) {
        ReviewSubmissionSheet(
            place = place,
            isSubmitting = isSubmittingReview,
            onDismiss = { showReviewSheet = false },
            onSubmitReview = { author, role, stepFree, lifts, washrooms, seating, signs, comment ->
                onSubmitReview(author, role, stepFree, lifts, washrooms, seating, signs, comment)
                showReviewSheet = false
            }
        )
    }

    if (showAddPhotosSheet) {
        AddPhotosSheet(
            venueName = place.name,
            existingPhotoCount = carouselPhotos.size,
            drafts = addPhotosDrafts,
            isUploading = isUploadingPhotos,
            statusMessage = photoUploadMessage,
            onDraftsChange = onAddPhotosDraftsChange,
            onUploadClick = onUploadAddPhotos,
            onRetryPhoto = onRetryAddPhoto,
            onCancelPhoto = onCancelAddPhoto,
            onDismiss = {
                showAddPhotosSheet = false
                onClearAddPhotosDrafts()
            }
        )
    }

    if (showBarrierSheet) {
        ReportBarrierSheet(
            placeName = place.name,
            isSubmitting = isSubmittingBarrier,
            onDismiss = { showBarrierSheet = false },
            onSubmit = { stage, title, description, severity, durationHours ->
                onReportBarrier(stage, title, description, severity, durationHours)
                showBarrierSheet = false
            }
        )
    }

    if (showVisitPlanSheet) {
        VisitPlanSheet(
            placeName = place.name,
            existingPlan = placeStats.visitPlan,
            onDismiss = { showVisitPlanSheet = false },
            onSave = { dateLabel, notes ->
                onSaveVisitPlan(dateLabel, notes)
                showVisitPlanSheet = false
            },
            onAddChecklistItem = onAddChecklistItem,
            onToggleChecklistItem = onToggleChecklistItem,
            onDeletePlan = {
                onDeleteVisitPlan()
                showVisitPlanSheet = false
            }
        )
    }
}

@Composable
private fun CategoryScoreBar(
    category: AccessibilityCategory,
    score: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = String.format(Locale.US, "%.1f / 5.0", score),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        LinearProgressIndicator(
            progress = { (score / 5.0f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = when {
                score >= 4.5f -> ScoreExcellent
                score >= 3.8f -> ScoreGood
                score >= 2.8f -> ScoreModerate
                else -> ScoreChallenging
            },
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

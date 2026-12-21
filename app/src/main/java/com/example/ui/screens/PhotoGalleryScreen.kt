package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlaceWithStats
import com.example.model.VenuePhoto
import com.example.model.resolveCarouselPhotos
import com.example.ui.components.CarouselPhotoImage
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-Screen Photo Gallery viewer with:
 * - Pitch-black background, swipe paging, pinch & double-tap zoom
 * - Image counter (e.g., 2 / 8), prev/next arrows, close button
 * - Accessibility category badge, description, and upload date
 * - Play / Pause slideshow toggle (automatically pauses when zoomed or dragged)
 * - Report Photo action for community moderation
 */
@Composable
fun PhotoGalleryScreen(
    placeStats: PlaceWithStats,
    initialIndex: Int = 0,
    remotePhotos: List<VenuePhoto> = emptyList(),
    onReportPhoto: (venueId: String, photoId: String, reason: String, details: String) -> Unit = { _, _, _, _ -> },
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val reducedMotion = LocalReducedMotion.current
    val coroutineScope = rememberCoroutineScope()
    val photos = remember(placeStats.place, remotePhotos) {
        placeStats.place.resolveCarouselPhotos(remotePhotos)
    }
    val safeStart = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { photos.size.coerceAtLeast(1) })

    var isSlideshowPlaying by remember { mutableStateOf(false) }
    var activeZoomScale by remember { mutableFloatStateOf(1f) }
    var showReportDialog by remember { mutableStateOf(false) }

    val activeItem = photos.getOrNull(pagerState.currentPage)

    // Auto-pause slideshow if user zooms in or starts dragging
    LaunchedEffect(activeZoomScale, pagerState.isScrollInProgress) {
        if (activeZoomScale > 1.05f || pagerState.isScrollInProgress) {
            isSlideshowPlaying = false
        }
    }

    LaunchedEffect(isSlideshowPlaying, pagerState.currentPage, photos.size) {
        if (!isSlideshowPlaying || reducedMotion || photos.size <= 1) return@LaunchedEffect
        delay(3000L)
        if (isSlideshowPlaying && activeZoomScale <= 1.05f && !pagerState.isScrollInProgress) {
            val next = (pagerState.currentPage + 1) % photos.size
            pagerState.animateScrollToPage(
                page = next,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("photo_gallery_screen")
    ) {
        if (photos.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    tint = Color(0xFF7D9085),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No photos available.",
                    color = Color(0xFFD5DFD9),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeZoomScale <= 1.05f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                var scale by remember(page) { mutableFloatStateOf(1f) }
                var offset by remember(page) { mutableStateOf(Offset.Zero) }
                val item = photos[page]

                LaunchedEffect(scale, pagerState.currentPage) {
                    if (page == pagerState.currentPage) {
                        activeZoomScale = scale
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.4f
                                    isSlideshowPlaying = false
                                }
                            })
                        }
                        .pointerInput(page) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                if (nextScale > 1.05f) isSlideshowPlaying = false
                                offset = if (nextScale > 1.01f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CarouselPhotoImage(
                        item = item,
                        contentDescription = "Photo ${page + 1} of ${photos.size} for ${placeStats.place.name}, ${item.category.label}",
                        useThumbnail = false,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }
            }
        }

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("photo_gallery_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close photo gallery",
                    tint = Color.White
                )
            }

            if (photos.isNotEmpty()) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${photos.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.testTag("photo_gallery_counter")
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photos.size > 1 && !reducedMotion) {
                    IconButton(
                        onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("photo_gallery_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isSlideshowPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isSlideshowPlaying) "Pause slideshow" else "Play slideshow",
                            tint = if (isSlideshowPlaying) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                }
                if (activeItem != null) {
                    IconButton(
                        onClick = {
                            isSlideshowPlaying = false
                            showReportDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("photo_gallery_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Report photo",
                            tint = Color(0xFFD0D9D4)
                        )
                    }
                }
            }
        }

        // Prev / Next manual arrows
        if (photos.size > 1 && activeZoomScale <= 1.05f) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        isSlideshowPlaying = false
                        val prev = if (pagerState.currentPage == 0) photos.lastIndex else pagerState.currentPage - 1
                        coroutineScope.launch { pagerState.animateScrollToPage(prev) }
                    },
                    modifier = Modifier.testTag("photo_gallery_prev")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous photo",
                        tint = Color.White
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        isSlideshowPlaying = false
                        val next = (pagerState.currentPage + 1) % photos.size
                        coroutineScope.launch { pagerState.animateScrollToPage(next) }
                    },
                    modifier = Modifier.testTag("photo_gallery_next")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next photo",
                        tint = Color.White
                    )
                }
            }
        }

        // Bottom caption & metadata bar
        if (activeItem != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .navigationBarsPadding()
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = activeItem.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (activeItem.uploadedDateLabel.isNotBlank()) {
                        Text(
                            text = activeItem.uploadedDateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFAAB7B0)
                        )
                    }
                }
                Text(
                    text = placeStats.place.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeItem.description.isNotBlank()) {
                    Text(
                        text = activeItem.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0E8E3),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFAAB7B0)
                    )
                }
            }
        }
    }

    if (showReportDialog && activeItem != null) {
        ReportPhotoDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReportPhoto(placeStats.place.id, activeItem.id, reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun ReportPhotoDialog(
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf(
        "Incorrect or misleading photo",
        "Contains faces or private info",
        "Outdated accessibility condition",
        "Inappropriate or spam content"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Photo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(reason, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(300) },
                    label = { Text("Additional details (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

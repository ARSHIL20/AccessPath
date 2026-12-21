package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.model.CarouselPhotoItem
import com.example.ui.theme.LocalAutoPlayCarousels
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable smart automatic venue image carousel supporting:
 * - Both remote Firebase Storage URLs (via Coil with disk/memory caching & retry) and local drawables
 * - Continuous right-to-left smooth horizontal sliding (default 3000ms interval, 450ms ease-in-out)
 * - Auto-pause on swipe, explicit pause button, app background, off-screen disposal, Reduced Motion, or Settings toggle
 * - Next-photo preloading
 * - Single-photo static mode (no autoplay, no dots)
 * - Zero-photo branded placeholder with optional Add Photo CTA
 */
@Composable
fun VenueImageCarousel(
    photos: List<CarouselPhotoItem>,
    venueName: String,
    modifier: Modifier = Modifier,
    autoPlayIntervalMs: Long = 3000L,
    autoPlayEnabled: Boolean = true,
    showControls: Boolean = true,
    showArrows: Boolean = false,
    showCategoryBadge: Boolean = false,
    useThumbnails: Boolean = false,
    cornerRadius: Dp = 0.dp,
    onPhotoClick: ((Int) -> Unit)? = null,
    onAddPhotoClick: (() -> Unit)? = null,
    testTagPrefix: String = "venue_carousel",
    prevArrowTestTag: String? = null,
    nextArrowTestTag: String? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val globalAutoPlay = LocalAutoPlayCarousels.current
    val reducedMotion = LocalReducedMotion.current
    val coroutineScope = rememberCoroutineScope()

    var isAppResumed by remember { mutableStateOf(true) }
    var isOnScreen by remember { mutableStateOf(true) }
    var userPaused by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppResumed = when (event) {
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isAppResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isOnScreen = false
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)

    // 0 photos — branded empty state placeholder
    if (photos.isEmpty()) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Color(0xFF0E1411))
                .testTag("${testTagPrefix}_empty"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A241F)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No photos available.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFD5DFD9)
                )
                if (onAddPhotoClick != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = onAddPhotoClick,
                        modifier = Modifier.testTag("${testTagPrefix}_add_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Photo",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        return
    }

    // 1 photo — static display (no autoplay, no dots, no arrows)
    if (photos.size == 1) {
        val single = photos.first()
        Box(
            modifier = modifier
                .clip(shape)
                .background(Color(0xFF0E1411))
                .clickable(enabled = onPhotoClick != null) { onPhotoClick?.invoke(0) }
                .testTag("${testTagPrefix}_single")
        ) {
            CarouselPhotoImage(
                item = single,
                contentDescription = "$venueName, ${single.category.label}" +
                    if (single.description.isNotBlank()) ": ${single.description}" else "",
                useThumbnail = useThumbnails,
                modifier = Modifier.fillMaxSize()
            )
            if (showCategoryBadge) {
                CategoryBadgeOverlay(
                    label = single.category.label,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }
        }
        return
    }

    // Multiple photos — continuous looping HorizontalPager
    val photoCount = photos.size
    val loopMultiplier = 200
    val startIndex = remember(photoCount) { (loopMultiplier / 2) * photoCount }
    val pagerState = rememberPagerState(
        initialPage = startIndex,
        pageCount = { loopMultiplier * photoCount }
    )
    val currentRealIndex = ((pagerState.currentPage % photoCount) + photoCount) % photoCount
    val activeItem = photos[currentRealIndex]

    val canAutoAdvance = autoPlayEnabled &&
        globalAutoPlay &&
        !reducedMotion &&
        !userPaused &&
        isAppResumed &&
        isOnScreen &&
        !pagerState.isScrollInProgress

    // Preload next photo for smooth sliding
    LaunchedEffect(currentRealIndex, photos, useThumbnails) {
        val nextItem = photos[(currentRealIndex + 1) % photoCount]
        val url = if (useThumbnails) nextItem.thumbnailUrl ?: nextItem.imageUrl else nextItem.imageUrl
        if (!url.isNullOrBlank()) {
            val request = ImageRequest.Builder(context)
                .data(url)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .build()
            context.imageLoader.enqueue(request)
        }
    }

    // Autoplay loop — pauses immediately when any condition turns false
    LaunchedEffect(canAutoAdvance, autoPlayIntervalMs, pagerState.currentPage) {
        if (!canAutoAdvance) return@LaunchedEffect
        delay(autoPlayIntervalMs.coerceAtLeast(1500L))
        if (!pagerState.isScrollInProgress && isAppResumed && isOnScreen && !userPaused) {
            pagerState.animateScrollToPage(
                page = pagerState.currentPage + 1,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0E1411))
            .testTag(testTagPrefix)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = "$venueName photo carousel, showing image ${currentRealIndex + 1} of $photoCount"
                }
        ) { virtualPage ->
            val realIdx = ((virtualPage % photoCount) + photoCount) % photoCount
            val item = photos[realIdx]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = onPhotoClick != null) {
                        onPhotoClick?.invoke(realIdx)
                    }
            ) {
                CarouselPhotoImage(
                    item = item,
                    contentDescription = "$venueName, ${item.category.label}",
                    useThumbnail = useThumbnails,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Bottom gradient scrim for crisp dots & badges
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(68.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                    )
                )
        )

        // Optional category badge on hero views
        if (showCategoryBadge) {
            CategoryBadgeOverlay(
                label = activeItem.category.label,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 36.dp)
            )
        }

        // Prev / Next arrows for hero mode or manual control
        if (showArrows) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
            ) {
                IconButton(
                    onClick = {
                        userPaused = true
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                page = (pagerState.currentPage - 1).coerceAtLeast(0),
                                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                            )
                        }
                    },
                    modifier = Modifier.testTag(prevArrowTestTag ?: "${testTagPrefix}_prev")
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
                    .padding(end = 8.dp)
            ) {
                IconButton(
                    onClick = {
                        userPaused = true
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                page = pagerState.currentPage + 1,
                                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                            )
                        }
                    },
                    modifier = Modifier.testTag(nextArrowTestTag ?: "${testTagPrefix}_next")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next photo",
                        tint = Color.White
                    )
                }
            }
        }

        // Counter badge (top-end or bottom-start when compact)
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 10.dp)
                .testTag("${testTagPrefix}_counter")
        ) {
            Text(
                text = "${currentRealIndex + 1}/$photoCount",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // Visible Play / Pause control
        if (showControls && autoPlayEnabled && globalAutoPlay && !reducedMotion) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 4.dp)
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clickable { userPaused = !userPaused }
                    .testTag("${testTagPrefix}_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (userPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (userPaused) "Resume photo slideshow" else "Pause photo slideshow",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Pagination dots (neon-green active indicator)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .animateContentSize()
                .testTag("${testTagPrefix}_dots"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val maxDots = photoCount.coerceAtMost(8)
            val activeDot = currentRealIndex % maxDots
            repeat(maxDots) { idx ->
                val isSelected = idx == activeDot
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isSelected) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.48f)
                        )
                )
            }
        }
    }
}

@Composable
private fun CategoryBadgeOverlay(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xCC0A110E),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CarouselPhotoImage(
    item: CarouselPhotoItem,
    contentDescription: String,
    modifier: Modifier = Modifier,
    useThumbnail: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop
) {
    var retryKey by remember(item.id) { mutableIntStateOf(0) }
    val url = if (useThumbnail) item.thumbnailUrl ?: item.imageUrl else item.imageUrl

    if (!url.isNullOrBlank()) {
        val context = LocalContext.current
        val request = remember(url, retryKey) {
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .setParameter("retry_key", retryKey, memoryCacheKey = null)
                .build()
        }
        SubcomposeAsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        ) {
            when (painter.state) {
                is AsyncImagePainter.State.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF141B17))
                    )
                }
                is AsyncImagePainter.State.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF141A17))
                            .clickable { retryKey += 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.BrokenImage,
                                contentDescription = null,
                                tint = Color(0xFF8C9E94),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Tap to retry",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                else -> SubcomposeAsyncImageContent()
            }
        }
    } else if (item.drawableRes != null) {
        Image(
            painter = painterResource(id = item.drawableRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF141A17)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = contentDescription,
                tint = Color(0xFF7D9085),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

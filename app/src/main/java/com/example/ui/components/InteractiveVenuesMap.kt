package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.model.AccessibilityProfile
import com.example.model.AppCity
import com.example.model.Place
import com.example.model.PlaceWithStats
import com.example.model.ScoreLevel
import com.example.model.SuitabilityStatus
import com.example.model.SupportedCities
import com.example.model.VenuePhoto
import com.example.model.resolveImageRes
import com.example.ui.theme.AppMotion
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ScoreChallenging
import com.example.ui.theme.ScoreExcellent
import com.example.ui.theme.ScoreGood
import com.example.ui.theme.ScoreModerate
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

data class MapNormalizedPoint(val x: Float, val y: Float)

data class VenueCluster(
    val id: String,
    val centerScreen: Offset,
    val items: List<PlaceWithStats>,
    val averageScore: Float
)

fun resolveNormalizedCoords(
    place: Place,
    city: AppCity = SupportedCities.byId(place.cityId)
): MapNormalizedPoint? {
    val hasValidNormalized = place.mapX.isFinite() && place.mapY.isFinite() &&
        place.mapX in 0.0f..1.0f && place.mapY in 0.0f..1.0f
    val hasValidGeo = place.lat.isFinite() && place.lng.isFinite() &&
        place.lat in -90.0..90.0 && place.lng in -180.0..180.0 &&
        !(place.lat == 0.0 && place.lng == 0.0)

    if (!hasValidNormalized && !hasValidGeo) return null

    if (hasValidNormalized && (place.mapX != 0.5f || place.mapY != 0.5f)) {
        return MapNormalizedPoint(
            x = place.mapX.coerceIn(0.06f, 0.94f),
            y = place.mapY.coerceIn(0.10f, 0.90f)
        )
    }

    if (hasValidGeo) {
        val lngSpan = (city.maxLng - city.minLng).takeIf { it > 0.0001 } ?: 0.08
        val latSpan = (city.maxLat - city.minLat).takeIf { it > 0.0001 } ?: 0.06
        val nx = ((place.lng - city.minLng) / lngSpan).toFloat().coerceIn(0.06f, 0.94f)
        val ny = (1.0 - (place.lat - city.minLat) / latSpan).toFloat().coerceIn(0.10f, 0.90f)
        return MapNormalizedPoint(nx, ny)
    }

    return if (hasValidNormalized) MapNormalizedPoint(place.mapX, place.mapY) else null
}

fun mapNormalizedToScreen(
    point: MapNormalizedPoint,
    widthPx: Float,
    heightPx: Float,
    zoom: Float,
    pan: Offset
): Offset {
    val padX = widthPx * 0.08f
    val padY = heightPx * 0.16f
    val usableW = (widthPx * 0.84f).coerceAtLeast(1f)
    val usableH = (heightPx * 0.58f).coerceAtLeast(1f)

    val worldX = padX + point.x * usableW
    val worldY = padY + point.y * usableH

    val cx = widthPx / 2f
    val cy = heightPx / 2f

    return Offset(
        x = cx + (worldX - cx) * zoom + pan.x,
        y = cy + (worldY - cy) * zoom + pan.y
    )
}

fun clampMapPan(pan: Offset, zoom: Float, widthPx: Float, heightPx: Float): Offset {
    val maxPanX = (widthPx * (zoom - 1f)) / 2f + widthPx * 0.12f
    val maxPanY = (heightPx * (zoom - 1f)) / 2f + heightPx * 0.12f
    return Offset(
        x = pan.x.coerceIn(-maxPanX, maxPanX),
        y = pan.y.coerceIn(-maxPanY, maxPanY)
    )
}

fun clusterVenues(
    positioned: List<Pair<PlaceWithStats, Offset>>,
    userProfile: AccessibilityProfile,
    clusterRadiusPx: Float,
    zoom: Float
): List<VenueCluster> {
    if (positioned.isEmpty()) return emptyList()
    if (zoom >= 2.0f) {
        return positioned.map { (item, pos) ->
            VenueCluster(
                id = item.place.id,
                centerScreen = pos,
                items = listOf(item),
                averageScore = item.personalizedScore(userProfile)
            )
        }
    }

    val used = BooleanArray(positioned.size)
    val clusters = mutableListOf<VenueCluster>()

    for (i in positioned.indices) {
        if (used[i]) continue
        used[i] = true
        val (anchorItem, anchorPos) = positioned[i]
        val group = mutableListOf(anchorItem)
        var sumX = anchorPos.x
        var sumY = anchorPos.y

        for (j in i + 1 until positioned.size) {
            if (used[j]) continue
            val (candidateItem, candidatePos) = positioned[j]
            val dist = hypot(candidatePos.x - anchorPos.x, candidatePos.y - anchorPos.y)
            if (dist <= clusterRadiusPx) {
                used[j] = true
                group.add(candidateItem)
                sumX += candidatePos.x
                sumY += candidatePos.y
            }
        }

        val avgScore = group.map { it.personalizedScore(userProfile) }.average().toFloat()
        clusters.add(
            VenueCluster(
                id = if (group.size == 1) group.first().place.id else "cluster_${group.first().place.id}_${group.size}",
                centerScreen = Offset(sumX / group.size, sumY / group.size),
                items = group,
                averageScore = avgScore
            )
        )
    }

    return clusters
}

fun launchWalkingDirections(context: Context, place: Place) {
    val geoUri = Uri.parse("geo:${place.lat},${place.lng}?q=${place.lat},${place.lng}(${Uri.encode(place.name)})")
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val webUri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=${place.lat},${place.lng}&travelmode=walking"
    )
    val webIntent = Intent(Intent.ACTION_VIEW, webUri)
    val launched = runCatching {
        context.startActivity(geoIntent)
        true
    }.getOrElse {
        runCatching {
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }
    if (!launched) {
        Toast.makeText(
            context,
            "No maps app available to open walking directions.",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveVenuesMap(
    places: List<PlaceWithStats>,
    userProfile: AccessibilityProfile,
    onPlaceSelected: (String) -> Unit,
    activeCity: AppCity = SupportedCities.SAN_FRANCISCO,
    selectedPlaceId: String? = null,
    onSelectMapPlace: ((String?) -> Unit)? = null,
    initialZoom: Float = 1.0f,
    initialPan: Offset = Offset.Zero,
    onCameraChanged: ((zoom: Float, pan: Offset) -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onOpenListView: (() -> Unit)? = null,
    onResetFilters: (() -> Unit)? = null,
    distanceLabelFor: ((PlaceWithStats) -> String?)? = null,
    venuePhotosByPlaceId: Map<String, List<VenuePhoto>> = emptyMap(),
    onToggleBookmark: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current

    val mapsApiKey = remember { runCatching { BuildConfig.MAPS_API_KEY }.getOrDefault("") }
    val hasLiveMapsKey = mapsApiKey.isNotBlank() &&
        mapsApiKey != "MY_MAPS_API_KEY" &&
        mapsApiKey != "null"

    var localSelectedId by remember { mutableStateOf(selectedPlaceId) }
    val activeSelectedId = if (onSelectMapPlace != null) selectedPlaceId else localSelectedId
    fun setSelectedId(id: String?) {
        if (onSelectMapPlace != null) onSelectMapPlace(id) else localSelectedId = id
    }

    var targetZoom by remember { mutableFloatStateOf(initialZoom.coerceIn(1.0f, 3.6f)) }
    var targetPan by remember { mutableStateOf(initialPan) }

    LaunchedEffect(initialZoom, initialPan) {
        targetZoom = initialZoom.coerceIn(1.0f, 3.6f)
        targetPan = initialPan
    }

    val animSpec = remember(reducedMotion) {
        if (reducedMotion) snap<Float>() else spring<Float>(stiffness = 500f)
    }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = animSpec,
        label = "map_zoom"
    )
    val animatedPanX by animateFloatAsState(
        targetValue = targetPan.x,
        animationSpec = animSpec,
        label = "map_pan_x"
    )
    val animatedPanY by animateFloatAsState(
        targetValue = targetPan.y,
        animationSpec = animSpec,
        label = "map_pan_y"
    )
    val currentPan = Offset(animatedPanX, animatedPanY)

    var isMapInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(if (reducedMotion) 0L else 100L)
        isMapInitialized = true
    }

    var locationStatusBanner by remember { mutableStateOf<String?>(null) }
    var userLocationNorm by remember { mutableStateOf<MapNormalizedPoint?>(null) }
    var hasFineLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasFineLocationPermission = fineGranted || coarseGranted
        if (fineGranted || coarseGranted) {
            val loc = readLastKnownLocationSafe(context)
            if (loc != null) {
                val lngSpan = (activeCity.maxLng - activeCity.minLng).takeIf { it > 0.0001 } ?: 0.08
                val latSpan = (activeCity.maxLat - activeCity.minLat).takeIf { it > 0.0001 } ?: 0.06
                val nx = ((loc.longitude - activeCity.minLng) / lngSpan).toFloat()
                val ny = (1.0 - (loc.latitude - activeCity.minLat) / latSpan).toFloat()
                if (nx in 0.0f..1.0f && ny in 0.0f..1.0f) {
                    userLocationNorm = MapNormalizedPoint(nx, ny)
                    targetZoom = 1.65f
                    targetPan = Offset.Zero
                    locationStatusBanner = "Centered on your current GPS location"
                } else {
                    userLocationNorm = MapNormalizedPoint(0.50f, 0.46f)
                    targetZoom = 1.35f
                    targetPan = Offset.Zero
                    locationStatusBanner = "GPS acquired; centered on ${activeCity.shortName} hub"
                }
            } else {
                userLocationNorm = MapNormalizedPoint(0.50f, 0.46f)
                targetZoom = 1.35f
                targetPan = Offset.Zero
                locationStatusBanner = "Location unavailable on device; centered on ${activeCity.shortName} hub"
            }
            onCameraChanged?.invoke(targetZoom, targetPan)
        } else {
            locationStatusBanner = "Location permission denied; showing ${activeCity.shortName} venue map"
        }
    }

    fun requestMyLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        hasFineLocationPermission = hasFine || hasCoarse
        if (hasFine || hasCoarse) {
            val loc = readLastKnownLocationSafe(context)
            if (loc != null) {
                val lngSpan = (activeCity.maxLng - activeCity.minLng).takeIf { it > 0.0001 } ?: 0.08
                val latSpan = (activeCity.maxLat - activeCity.minLat).takeIf { it > 0.0001 } ?: 0.06
                val nx = ((loc.longitude - activeCity.minLng) / lngSpan).toFloat()
                val ny = (1.0 - (loc.latitude - activeCity.minLat) / latSpan).toFloat()
                if (nx in 0.0f..1.0f && ny in 0.0f..1.0f) {
                    userLocationNorm = MapNormalizedPoint(nx, ny)
                    locationStatusBanner = "Centered on your current GPS location"
                } else {
                    userLocationNorm = MapNormalizedPoint(0.50f, 0.46f)
                    locationStatusBanner = "GPS active; centered on ${activeCity.shortName} hub"
                }
            } else {
                userLocationNorm = MapNormalizedPoint(0.50f, 0.46f)
                locationStatusBanner = "Location unavailable; centered on ${activeCity.shortName} hub"
            }
            targetZoom = 1.6f
            targetPan = Offset.Zero
            onCameraChanged?.invoke(targetZoom, targetPan)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val validPlaceCoords = remember(places, activeCity.id) {
        places.mapNotNull { stats ->
            resolveNormalizedCoords(stats.place, activeCity)?.let { coords -> stats to coords }
        }
    }
    val invalidCoordCount = places.size - validPlaceCoords.size
    val activePlace = places.find { it.place.id == activeSelectedId }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("interactive_venues_map")
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val clusterRadiusPx = with(density) { 46.dp.toPx() }

        LaunchedEffect(activeSelectedId, widthPx, heightPx) {
            if (!hasLiveMapsKey && activeSelectedId != null && targetZoom > 1.4f && targetPan == Offset.Zero) {
                val targetCoord = validPlaceCoords.find { it.first.place.id == activeSelectedId }?.second
                if (targetCoord != null) {
                    val unpanned = mapNormalizedToScreen(targetCoord, widthPx, heightPx, targetZoom, Offset.Zero)
                    val desiredCenter = Offset(widthPx * 0.5f, heightPx * 0.40f)
                    val rawPan = desiredCenter - unpanned
                    targetPan = clampMapPan(rawPan, targetZoom, widthPx, heightPx)
                }
            }
        }

        val positionedVenues = remember(validPlaceCoords, widthPx, heightPx, animatedZoom, currentPan) {
            validPlaceCoords.map { (stats, norm) ->
                stats to mapNormalizedToScreen(norm, widthPx, heightPx, animatedZoom, currentPan)
            }
        }

        val clusters = remember(positionedVenues, userProfile, clusterRadiusPx, animatedZoom) {
            clusterVenues(positionedVenues, userProfile, clusterRadiusPx, animatedZoom)
        }

        fun applyZoom(newZoom: Float, focalPoint: Offset = Offset(widthPx / 2f, heightPx / 2f)) {
            val clampedZoom = newZoom.coerceIn(1.0f, 3.6f)
            val zoomFactor = clampedZoom / targetZoom
            val cx = widthPx / 2f
            val cy = heightPx / 2f
            val newPan = Offset(
                x = (targetPan.x - (focalPoint.x - cx)) * zoomFactor + (focalPoint.x - cx),
                y = (targetPan.y - (focalPoint.y - cy)) * zoomFactor + (focalPoint.y - cy)
            )
            targetZoom = clampedZoom
            targetPan = if (clampedZoom <= 1.01f) Offset.Zero else clampMapPan(newPan, clampedZoom, widthPx, heightPx)
            onCameraChanged?.invoke(targetZoom, targetPan)
        }

        fun recenterMap() {
            targetZoom = 1.0f
            targetPan = Offset.Zero
            onCameraChanged?.invoke(1.0f, Offset.Zero)
        }

        fun cycleNextVenuePin() {
            if (validPlaceCoords.isEmpty()) return
            val currentIdx = validPlaceCoords.indexOfFirst { it.first.place.id == activeSelectedId }
            val nextIdx = (currentIdx + 1) % validPlaceCoords.size
            val (nextStats, nextCoord) = validPlaceCoords[nextIdx]
            setSelectedId(nextStats.place.id)
            val nextZoom = targetZoom.coerceAtLeast(1.85f)
            val unpanned = mapNormalizedToScreen(nextCoord, widthPx, heightPx, nextZoom, Offset.Zero)
            val desiredCenter = Offset(widthPx * 0.5f, heightPx * 0.38f)
            val rawPan = desiredCenter - unpanned
            targetZoom = nextZoom
            targetPan = clampMapPan(rawPan, nextZoom, widthPx, heightPx)
            onCameraChanged?.invoke(targetZoom, targetPan)
        }

        if (hasLiveMapsKey) {
            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(
                    LatLng(activeCity.centerLat, activeCity.centerLng),
                    13.2f
                )
            }
            LaunchedEffect(activeCity.id) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(activeCity.centerLat, activeCity.centerLng),
                        13.2f
                    )
                )
            }
            LaunchedEffect(activeSelectedId) {
                activePlace?.place?.let { target ->
                    if (target.lat != 0.0 && target.lng != 0.0) {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(target.lat, target.lng),
                                15.0f
                            )
                        )
                    }
                }
            }

            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = hasFineLocationPermission
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    mapToolbarEnabled = false
                ),
                onMapClick = { setSelectedId(null) }
            ) {
                validPlaceCoords.forEach { (stats, _) ->
                    val p = stats.place
                    val hue = when (stats.personalizedScoreLevel(userProfile)) {
                        ScoreLevel.EXCELLENT -> BitmapDescriptorFactory.HUE_GREEN
                        ScoreLevel.GOOD -> BitmapDescriptorFactory.HUE_AZURE
                        ScoreLevel.MODERATE -> BitmapDescriptorFactory.HUE_ORANGE
                        ScoreLevel.CHALLENGING -> BitmapDescriptorFactory.HUE_RED
                    }
                    Marker(
                        state = remember(p.id, p.lat, p.lng) {
                            MarkerState(position = LatLng(p.lat, p.lng))
                        },
                        title = p.name,
                        snippet = "${stats.personalizedBadgeLabel(userProfile)} • ${String.format(Locale.US, "%.1f", stats.personalizedScore(userProfile))}★",
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            setSelectedId(p.id)
                            true
                        }
                    )
                }
            }
        } else {
            // Interactive Canvas fallback map (also handles tests and offline / unkeyed builds)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(widthPx, heightPx) {
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val nextZoom = (targetZoom * gestureZoom).coerceIn(1.0f, 3.6f)
                            val zoomRatio = nextZoom / targetZoom
                            val cx = widthPx / 2f
                            val cy = heightPx / 2f
                            val adjustedPan = Offset(
                                x = (targetPan.x - (centroid.x - cx)) * zoomRatio + (centroid.x - cx) + pan.x,
                                y = (targetPan.y - (centroid.y - cy)) * zoomRatio + (centroid.y - cy) + pan.y
                            )
                            targetZoom = nextZoom
                            targetPan = clampMapPan(adjustedPan, nextZoom, widthPx, heightPx)
                            onCameraChanged?.invoke(targetZoom, targetPan)
                        }
                    }
                    .pointerInput(widthPx, heightPx) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Scroll) {
                                    val change = event.changes.firstOrNull()
                                    val scrollDelta = change?.scrollDelta?.y ?: 0f
                                    if (scrollDelta != 0f) {
                                        val factor = if (scrollDelta < 0f) 1.15f else 0.87f
                                        applyZoom(targetZoom * factor, change?.position ?: Offset(widthPx / 2f, heightPx / 2f))
                                        change?.consume()
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(widthPx, heightPx) {
                        detectTapGestures(
                            onDoubleTap = { tapPos ->
                                if (targetZoom < 2.2f) {
                                    applyZoom(targetZoom * 1.65f, tapPos)
                                } else {
                                    recenterMap()
                                }
                            },
                            onTap = {
                                setSelectedId(null)
                            }
                        )
                    }
            ) {
                drawRect(color = Color(0xFFEAF0ED))

                val cx = size.width / 2f
                val cy = size.height / 2f

                withTransform({
                    translate(left = currentPan.x, top = currentPan.y)
                    scale(scaleX = animatedZoom, scaleY = animatedZoom, pivot = Offset(cx, cy))
                }) {
                    val waterPath = Path().apply {
                        moveTo(size.width * 0.65f, -size.height * 0.2f)
                        cubicTo(
                            size.width * 0.62f, size.height * 0.25f,
                            size.width * 0.75f, size.height * 0.40f,
                            size.width * 1.2f, size.height * 0.45f
                        )
                        lineTo(size.width * 1.2f, -size.height * 0.2f)
                        close()
                    }
                    drawPath(path = waterPath, color = Color(0xFFBAE6FD))

                    val riverPath = Path().apply {
                        moveTo(size.width * 0.65f, size.height * 0.40f)
                        cubicTo(
                            size.width * 0.58f, size.height * 0.55f,
                            size.width * 0.64f, size.height * 0.80f,
                            size.width * 0.70f, size.height * 1.2f
                        )
                        lineTo(size.width * 0.78f, size.height * 1.2f)
                        cubicTo(
                            size.width * 0.70f, size.height * 0.78f,
                            size.width * 0.66f, size.height * 0.52f,
                            size.width * 1.1f, size.height * 0.45f
                        )
                        close()
                    }
                    drawPath(path = riverPath, color = Color(0xFFBAE6FD))

                    drawCircle(
                        color = Color(0xFFD1FAE5),
                        radius = size.width * 0.19f,
                        center = Offset(size.width * 0.22f, size.height * 0.34f)
                    )
                    drawCircle(
                        color = Color(0xFFD1FAE5),
                        radius = size.width * 0.14f,
                        center = Offset(size.width * 0.55f, size.height * 0.19f)
                    )
                    drawCircle(
                        color = Color(0xFFD1FAE5),
                        radius = size.width * 0.11f,
                        center = Offset(size.width * 0.18f, size.height * 0.70f)
                    )

                    val streetColor = Color(0xFFD7E0DC)
                    for (i in 0..10) {
                        val y = size.height * (i / 10f)
                        drawLine(
                            color = streetColor,
                            start = Offset(-size.width * 0.2f, y),
                            end = Offset(size.width * 1.2f, y),
                            strokeWidth = 5f / animatedZoom.coerceAtLeast(1f)
                        )
                    }
                    for (i in 0..8) {
                        val x = size.width * (i / 8f)
                        drawLine(
                            color = streetColor,
                            start = Offset(x, -size.height * 0.2f),
                            end = Offset(x, size.height * 1.2f),
                            strokeWidth = 5f / animatedZoom.coerceAtLeast(1f)
                        )
                    }

                    drawLine(
                        color = Color(0xFF0284C7).copy(alpha = 0.42f),
                        start = Offset(0f, size.height * 0.48f),
                        end = Offset(size.width * 0.88f, size.height * 0.37f),
                        strokeWidth = 8f / animatedZoom.coerceAtLeast(1f)
                    )
                }
            }

            userLocationNorm?.let { userNorm ->
                val userPos = mapNormalizedToScreen(userNorm, widthPx, heightPx, animatedZoom, currentPan)
                if (userPos.x in -30f..(widthPx + 30f) && userPos.y in -30f..(heightPx + 30f)) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (userPos.x - with(density) { 14.dp.toPx() }).roundToInt(),
                                    (userPos.y - with(density) { 14.dp.toPx() }).roundToInt()
                                )
                            }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2563EB).copy(alpha = 0.22f))
                            .semantics { contentDescription = "Your current location marker" }
                            .testTag("map_user_location_dot"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2563EB))
                                .border(2.5.dp, Color.White, CircleShape)
                        )
                    }
                }
            }

            clusters.forEach { cluster ->
                val pos = cluster.centerScreen
                if (pos.x < -80f || pos.x > widthPx + 80f || pos.y < -80f || pos.y > heightPx + 80f) {
                    return@forEach
                }

                if (cluster.items.size > 1) {
                    val clusterColor = when {
                        cluster.averageScore >= 4.5f -> ScoreExcellent
                        cluster.averageScore >= 3.8f -> ScoreGood
                        cluster.averageScore >= 2.8f -> ScoreModerate
                        else -> ScoreChallenging
                    }
                    val halfSizePx = with(density) { 24.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pos.x - halfSizePx).roundToInt(),
                                    (pos.y - halfSizePx).roundToInt()
                                )
                            }
                            .size(AppSpacing.minTouchTarget)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(3.dp, clusterColor, CircleShape)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Cluster of ${cluster.items.size} venues, average score ${String.format(Locale.US, "%.1f", cluster.averageScore)}. Activate to zoom in."
                            }
                            .clickable {
                                applyZoom((targetZoom * 1.85f).coerceAtLeast(2.1f), pos)
                            }
                            .testTag("map_cluster_${cluster.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${cluster.items.size}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = clusterColor,
                                lineHeight = 14.sp
                            )
                            Text(
                                text = "pins",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 10.sp
                            )
                        }
                    }
                } else {
                    val placeStats = cluster.items.first()
                    val place = placeStats.place
                    val isSelected = place.id == activeSelectedId
                    val score = placeStats.personalizedScore(userProfile)
                    val scoreLevel = placeStats.personalizedScoreLevel(userProfile)
                    val pinColor = when (scoreLevel) {
                        ScoreLevel.EXCELLENT -> ScoreExcellent
                        ScoreLevel.GOOD -> ScoreGood
                        ScoreLevel.MODERATE -> ScoreModerate
                        ScoreLevel.CHALLENGING -> ScoreChallenging
                    }

                    val pinHalfW = with(density) { 28.dp.toPx() }
                    val pinH = with(density) { 30.dp.toPx() }

                    Column(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pos.x - pinHalfW).roundToInt(),
                                    (pos.y - pinH).roundToInt()
                                )
                            }
                            .minimumInteractiveComponentSize()
                            .semantics {
                                role = Role.Button
                                contentDescription = "${place.name}, ${placeStats.personalizedBadgeLabel(userProfile)}, rating ${String.format(Locale.US, "%.1f", score)} out of 5"
                            }
                            .clickable {
                                setSelectedId(place.id)
                            }
                            .testTag("pin_${place.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .shadow(elevation = if (isSelected) 8.dp else 3.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(pinColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.5.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", score),
                                    color = Color.White,
                                    fontSize = if (isSelected) 12.sp else 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(if (isSelected) 13.dp else 11.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset(y = (-2).dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(pinColor)
                        )

                        if (isSelected || animatedZoom >= 1.75f) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(6.dp),
                                shadowElevation = 2.dp,
                                modifier = Modifier.widthIn(max = 128.dp)
                            ) {
                                Text(
                                    text = place.name,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Overlay Row: Info/Legend + "Search this area" + Right Action Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(AppSpacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("illustrative_map_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (hasLiveMapsKey) {
                                "Google Maps Live View • ${activeCity.shortName}"
                            } else {
                                "Live Google Maps tiles require MAPS_API_KEY in Secrets; interactive accessibility map active"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            LegendItem(ScoreExcellent, "4.5+")
                            LegendItem(ScoreGood, "3.8+")
                            LegendItem(ScoreModerate, "2.8+")
                            LegendItem(ScoreChallenging, "Barrier/<2.8")
                            if (!hasLiveMapsKey) {
                                Text(
                                    text = "• ${String.format(Locale.US, "%.1fx", animatedZoom)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (targetZoom > 1.05f || targetPan != Offset.Zero) {
                    Surface(
                        onClick = {
                            locationStatusBanner = "Showing ${validPlaceCoords.size} verified venues in ${activeCity.shortName}"
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 3.dp,
                        modifier = Modifier.testTag("map_search_area_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Search this area",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                if (invalidCoordCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("map_invalid_coords_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$invalidCoordCount venue(s) skipped due to invalid coordinates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = locationStatusBanner != null,
                    enter = fadeIn(AppMotion.fastTween(reducedMotion)),
                    exit = fadeOut(AppMotion.fastTween(reducedMotion))
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("map_location_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = locationStatusBanner ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { locationStatusBanner = null },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss location notice",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Consolidated Top-Right Map Control Stack
            Column(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 4.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (onOpenListView != null && !isFullscreen) {
                            IconButton(
                                onClick = onOpenListView,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_list_equivalent_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = "Switch to venue list view",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider(modifier = Modifier.width(32.dp))
                        }

                        if (onToggleFullscreen != null) {
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = if (isFullscreen) "Exit fullscreen map" else "Enter fullscreen map",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalDivider(modifier = Modifier.width(32.dp))
                        }

                        IconButton(
                            onClick = { recenterMap() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_recenter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = "Reset and recenter map",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(modifier = Modifier.width(32.dp))

                        IconButton(
                            onClick = { requestMyLocation() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_my_location_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Center on my location",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(modifier = Modifier.width(32.dp))

                        IconButton(
                            onClick = { cycleNextVenuePin() },
                            enabled = validPlaceCoords.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_next_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Focus next venue pin",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (!hasLiveMapsKey) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shadowElevation = 4.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { applyZoom(targetZoom * 1.35f) },
                                enabled = targetZoom < 3.55f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_zoom_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Zoom in",
                                    tint = if (targetZoom < 3.55f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                            }

                            HorizontalDivider(modifier = Modifier.width(32.dp))

                            IconButton(
                                onClick = { applyZoom(targetZoom / 1.35f) },
                                enabled = targetZoom > 1.02f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_zoom_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Zoom out",
                                    tint = if (targetZoom > 1.02f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }

        if (places.isEmpty() && isMapInitialized) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(AppSpacing.xl)
                    .testTag("map_empty_state"),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No venues match current filters",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Reset search or category filters to view all venue pins.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onResetFilters != null) {
                        Button(onClick = onResetFilters) {
                            Text("Show All Venues")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !isMapInitialized,
            enter = fadeIn(AppMotion.fastTween(reducedMotion)),
            exit = fadeOut(AppMotion.fastTween(reducedMotion)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                    .testTag("map_loading_indicator"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "Loading ${activeCity.shortName} map...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activePlace != null,
            enter = slideInVertically(AppMotion.standardTween(reducedMotion)) { it } + fadeIn(AppMotion.fastTween(reducedMotion)),
            exit = slideOutVertically(AppMotion.standardTween(reducedMotion)) { it } + fadeOut(AppMotion.fastTween(reducedMotion)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (activePlace != null) {
                val place = activePlace.place
                val personalizedScore = activePlace.personalizedScore(userProfile)
                val insightLine = activePlace.personalizedInsight(userProfile)
                val distanceLabel = distanceLabelFor?.invoke(activePlace)
                val remoteCoverUrl = remember(place, venuePhotosByPlaceId) {
                    venuePhotosByPlaceId[place.id]
                        .orEmpty()
                        .firstOrNull {
                            it.moderationStatus != com.example.model.PhotoModerationStatus.FLAGGED &&
                                it.downloadUrl.isNotBlank()
                        }
                        ?.let { it.thumbnailUrl.ifBlank { it.downloadUrl } }
                }
                val thumbImg = place.resolveImageRes()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.lg)
                        .clickable { onPlaceSelected(place.id) }
                        .testTag("map_preview_card_${place.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    !remoteCoverUrl.isNullOrBlank() -> {
                                        SubcomposeAsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(remoteCoverUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "Photo of ${place.name}",
                                            contentScale = ContentScale.Crop,
                                            error = {
                                                if (thumbImg != 0) {
                                                    Image(
                                                        painter = painterResource(id = thumbImg),
                                                        contentDescription = "Photo of ${place.name}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PhotoCamera,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    thumbImg != 0 -> {
                                        Image(
                                            painter = painterResource(id = thumbImg),
                                            contentDescription = "Photo of ${place.name}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoCamera,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(place.category)
                                        append(" • ")
                                        append(place.neighborhood)
                                        if (!distanceLabel.isNullOrBlank()) {
                                            append(" • ")
                                            append(distanceLabel)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = place.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", personalizedScore)} ★",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    activePlace.canIVisit?.let { assessment ->
                                        AccessPathStatusBadge(
                                            status = assessment.status,
                                            matchPercentage = assessment.matchPercentage
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { setSelectedId(null) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("map_preview_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close venue preview",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (onToggleBookmark != null) {
                                    IconButton(
                                        onClick = { onToggleBookmark(place.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("map_preview_bookmark_button")
                                    ) {
                                        Icon(
                                            imageVector = if (place.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = if (place.isBookmarked) "Remove ${place.name} from saved" else "Save ${place.name}",
                                            tint = if (place.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = insightLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { launchWalkingDirections(context, place) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("map_directions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Directions,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Directions", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }

                            Button(
                                onClick = { onPlaceSelected(place.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = AppSpacing.minTouchTarget)
                                    .testTag("map_view_details_button")
                            ) {
                                Text("View Details", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocationSafe(context: Context): Location? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var best: Location? = null
        for (provider in providers) {
            if (lm.isProviderEnabled(provider)) {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                    best = loc
                }
            }
        }
        best
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

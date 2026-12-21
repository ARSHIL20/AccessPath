package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.ADD_VENUE_ACCESSIBILITY_FEATURES
import com.example.model.AddVenueFormPayload
import com.example.model.AppCity
import com.example.model.FeatureAvailability
import com.example.model.PendingPhotoUpload
import com.example.model.SupportedCities
import com.example.model.VENUE_CATEGORIES
import com.example.model.defaultAddVenueFeatureStates
import com.example.ui.theme.AppSpacing
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceSheet(
    isSubmitting: Boolean = false,
    activeCity: AppCity = SupportedCities.SAN_FRANCISCO,
    onDismiss: () -> Unit,
    onAddPlace: (AddVenueFormPayload) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(VENUE_CATEGORIES.first()) }
    var address by remember { mutableStateOf("") }
    var city by remember(activeCity.id) { mutableStateOf(activeCity.shortName) }
    var state by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var openingHours by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var barrierNotes by remember { mutableStateOf("") }

    var selectedLat by remember(activeCity.id) { mutableDoubleStateOf(activeCity.centerLat) }
    var selectedLng by remember(activeCity.id) { mutableDoubleStateOf(activeCity.centerLng) }
    var locationStatusText by remember(activeCity.id) {
        mutableStateOf("Map center: ${activeCity.displayName} (${formatCoord(activeCity.centerLat)}, ${formatCoord(activeCity.centerLng)})")
    }

    // All 15 accessibility features ALWAYS default to Unknown (never auto-marked available!)
    var featureStates by remember { mutableStateOf(defaultAddVenueFeatureStates()) }
    var pendingPhotos by remember { mutableStateOf<List<PendingPhotoUpload>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val tryReadDeviceLocation: () -> Unit = {
        val loc = readLastKnownLocation(context)
        if (loc != null) {
            selectedLat = loc.first
            selectedLng = loc.second
            locationStatusText = "Current GPS: ${formatCoord(loc.first)}, ${formatCoord(loc.second)}"
        } else {
            locationStatusText = "No recent GPS fix available. Using ${activeCity.displayName} map center."
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            tryReadDeviceLocation()
        } else {
            locationStatusText = "Location permission denied. Using ${activeCity.displayName} map center."
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        modifier = modifier.testTag("add_place_sheet"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .verticalScroll(rememberScrollState())
                .padding(bottom = AppSpacing.xl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Venue",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Share verified accessibility details and photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.size(AppSpacing.minTouchTarget)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close add venue form")
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            // Section 1: Venue Information
            SectionHeader(title = "Venue Information", subtitle = "Required fields are marked with *")
            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Venue Name *") },
                placeholder = { Text("e.g. City Central Hospital") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_place_name_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Text(
                text = "Venue Category *",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VENUE_CATEGORIES.forEach { option ->
                    val selected = category == option
                    FilterChip(
                        selected = selected,
                        onClick = { category = option },
                        label = { Text(option, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("category_chip_${option.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    errorMessage = null
                },
                label = { Text("Full Address *") },
                placeholder = { Text("Street, building number, landmark") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_place_address_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state,
                    onValueChange = { state = it },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.take(12) },
                    label = { Text("PIN Code") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = openingHours,
                    onValueChange = { openingHours = it },
                    label = { Text("Opening & Closing Hours") },
                    placeholder = { Text("9 AM – 8 PM") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it.take(30) },
                    label = { Text("Contact (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it.take(200) },
                    label = { Text("Website (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(800) },
                label = { Text("Description") },
                placeholder = { Text("Describe entrances, slopes, parking, and visitor tips...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            // Location selector + Use Current Location
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101613),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF28332D), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Map Location",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = locationStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val fineGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                tryReadDeviceLocation()
                            } else {
                                locationPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("use_current_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("GPS", maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))
            HorizontalDivider(color = Color(0xFF24302A))
            Spacer(modifier = Modifier.height(AppSpacing.md))

            // Section 2: Accessibility Information (15 tri-state features defaulting to Unknown)
            SectionHeader(
                title = "Accessibility Information",
                subtitle = "Unconfirmed features stay Unknown until you select Available or Not Available"
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ADD_VENUE_ACCESSIBILITY_FEATURES.forEach { feature ->
                    val currentState = featureStates[feature.id] ?: FeatureAvailability.UNKNOWN
                    TriStateFeatureRow(
                        featureId = feature.id,
                        label = feature.label,
                        selected = currentState,
                        onSelect = { next ->
                            featureStates = featureStates.toMutableMap().apply { put(feature.id, next) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = barrierNotes,
                onValueChange = { barrierNotes = it.take(450) },
                label = { Text("Barrier Details (optional)") },
                placeholder = { Text("Note steps, narrow gates, broken lifts, steep ramps...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg))
            HorizontalDivider(color = Color(0xFF24302A))
            Spacer(modifier = Modifier.height(AppSpacing.md))

            // Section 3: Multi-photo upload
            VenuePhotoUploadSection(
                photos = pendingPhotos,
                onPhotosChange = { pendingPhotos = it },
                allowCoverSelection = true,
                isUploading = isSubmitting
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (name.trim().isBlank() || address.trim().isBlank()) {
                            errorMessage = "Venue name and full address are required."
                            return@Button
                        }
                        onAddPlace(
                            AddVenueFormPayload(
                                name = name.trim(),
                                category = category,
                                address = address.trim(),
                                city = city.trim().ifBlank { activeCity.shortName },
                                state = state.trim(),
                                pinCode = pinCode.trim(),
                                description = description.trim(),
                                openingHours = openingHours.trim().ifBlank { "Hours not specified" },
                                contactPhone = contactPhone.trim(),
                                website = website.trim(),
                                lat = selectedLat,
                                lng = selectedLng,
                                featureStates = featureStates,
                                barrierNotes = barrierNotes.trim(),
                                pendingPhotos = pendingPhotos
                            )
                        )
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("confirm_add_place_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    val label = if (isSubmitting) {
                        if (pendingPhotos.isNotEmpty()) "Saving & Uploading..." else "Saving..."
                    } else {
                        "Add Venue"
                    }
                    Text(label, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TriStateFeatureRow(
    featureId: String,
    label: String,
    selected: FeatureAvailability,
    onSelect: (FeatureAvailability) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF121815),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF232E28), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TriStatePill(
                    text = "Available",
                    isSelected = selected == FeatureAvailability.AVAILABLE,
                    activeBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    activeBorder = MaterialTheme.colorScheme.primary,
                    activeText = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("feature_${featureId}_available"),
                    onClick = { onSelect(FeatureAvailability.AVAILABLE) }
                )
                TriStatePill(
                    text = "Not Available",
                    isSelected = selected == FeatureAvailability.UNAVAILABLE,
                    activeBg = MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                    activeBorder = MaterialTheme.colorScheme.error,
                    activeText = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("feature_${featureId}_unavailable"),
                    onClick = { onSelect(FeatureAvailability.UNAVAILABLE) }
                )
                TriStatePill(
                    text = "Unknown",
                    isSelected = selected == FeatureAvailability.UNKNOWN,
                    activeBg = Color(0xFF26312B),
                    activeBorder = Color(0xFF6B7F74),
                    activeText = Color(0xFFE5EEE9),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("feature_${featureId}_unknown"),
                    onClick = { onSelect(FeatureAvailability.UNKNOWN) }
                )
            }
        }
    }
}

@Composable
private fun TriStatePill(
    text: String,
    isSelected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) activeBg else Color(0xFF0C110E))
            .border(
                width = 1.dp,
                color = if (isSelected) activeBorder else Color(0xFF24302A),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isSelected) activeText else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        val best = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        best?.let { it.latitude to it.longitude }
    } catch (_: Exception) {
        null
    }
}

private fun formatCoord(v: Double): String = String.format(Locale.US, "%.4f", v)

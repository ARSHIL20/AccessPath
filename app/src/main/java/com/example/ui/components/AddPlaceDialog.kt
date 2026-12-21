package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccessibilityCategory
import com.example.ui.theme.AppSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceSheet(
    isSubmitting: Boolean = false,
    activeCity: com.example.model.AppCity = com.example.model.SupportedCities.SAN_FRANCISCO,
    onDismiss: () -> Unit,
    onAddPlace: (
        name: String,
        category: String,
        address: String,
        neighborhood: String,
        description: String,
        tags: Set<AccessibilityCategory>,
        amenities: List<String>,
        hours: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Public Facility") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember(activeCity.id) { mutableStateOf(activeCity.shortName) }
    var description by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("8:00 AM – 8:00 PM Daily") }

    var hasStepFree by remember { mutableStateOf(true) }
    var hasLifts by remember { mutableStateOf(true) }
    var hasWashrooms by remember { mutableStateOf(true) }
    var hasSeating by remember { mutableStateOf(false) }
    var hasWayfinding by remember { mutableStateOf(false) }

    var hasAutoDoors by remember { mutableStateOf(true) }
    var hasAdultChangingTable by remember { mutableStateOf(false) }
    var hasHearingLoop by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                        text = "Add Public Venue",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Adding to ${activeCity.displayName} • Verified features",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(AppSpacing.minTouchTarget)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close add venue form")
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Venue / Building Name *") },
                placeholder = { Text("e.g. City Central Postal Hub") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_place_name_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category *") },
                    placeholder = { Text("Transit, Museum...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = { Text("District") },
                    placeholder = { Text("Downtown") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    errorMessage = null
                },
                label = { Text("Street Address *") },
                placeholder = { Text("e.g. 100 Civic Blvd") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_place_address_input")
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it },
                label = { Text("Opening Hours") },
                placeholder = { Text("e.g. 9:00 AM – 6:00 PM") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(AppSpacing.sm))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Accessibility Overview") },
                placeholder = { Text("Describe ramps, hallways, and accessible entrances...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(AppSpacing.md))

            Text(
                text = "Accessibility Features",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Select each feature verified at this venue",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(AppSpacing.md))

            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                FacilityToggleItem(
                    category = AccessibilityCategory.STEP_FREE,
                    isChecked = hasStepFree,
                    onCheckedChange = { hasStepFree = it }
                )
                FacilityToggleItem(
                    category = AccessibilityCategory.LIFTS,
                    isChecked = hasLifts,
                    onCheckedChange = { hasLifts = it }
                )
                FacilityToggleItem(
                    category = AccessibilityCategory.ACCESSIBLE_WASHROOMS,
                    isChecked = hasWashrooms,
                    onCheckedChange = { hasWashrooms = it }
                )
                FacilityToggleItem(
                    category = AccessibilityCategory.SEATING,
                    isChecked = hasSeating,
                    onCheckedChange = { hasSeating = it }
                )
                FacilityToggleItem(
                    category = AccessibilityCategory.WAYFINDING,
                    isChecked = hasWayfinding,
                    onCheckedChange = { hasWayfinding = it }
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.md))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = "Additional Accommodations",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SpecializedToggleRow("Automatic push or sensor doors", hasAutoDoors) { hasAutoDoors = it }
                    SpecializedToggleRow("Adult changing bench / hoist", hasAdultChangingTable) { hasAdultChangingTable = it }
                    SpecializedToggleRow("Hearing loop induction system", hasHearingLoop) { hasHearingLoop = it }
                }
            }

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
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (name.trim().isBlank() || address.trim().isBlank()) {
                            errorMessage = "Venue name and street address are required."
                            return@Button
                        }

                        val tags = mutableSetOf<AccessibilityCategory>()
                        if (hasStepFree) tags.add(AccessibilityCategory.STEP_FREE)
                        if (hasLifts) tags.add(AccessibilityCategory.LIFTS)
                        if (hasWashrooms) tags.add(AccessibilityCategory.ACCESSIBLE_WASHROOMS)
                        if (hasSeating) tags.add(AccessibilityCategory.SEATING)
                        if (hasWayfinding) tags.add(AccessibilityCategory.WAYFINDING)

                        val amenities = mutableListOf<String>()
                        if (hasStepFree) amenities.add("Verified step-free level entry")
                        if (hasLifts) amenities.add("Elevator with accessible reach buttons")
                        if (hasWashrooms) amenities.add("Accessible restroom with safety grab rails")
                        if (hasSeating) amenities.add("Frequent resting seats and priority bays")
                        if (hasWayfinding) amenities.add("High-contrast signs and tactile floor strips")
                        if (hasAutoDoors) amenities.add("Automated motion-sensor sliding doors")
                        if (hasAdultChangingTable) amenities.add("Adult changing bench / hoist available")
                        if (hasHearingLoop) amenities.add("Hearing loop induction system")

                        onAddPlace(
                            name,
                            category,
                            address,
                            neighborhood,
                            description.ifBlank { "Community-contributed public venue." },
                            tags,
                            amenities,
                            hours
                        )
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = AppSpacing.minTouchTarget)
                        .testTag("confirm_add_place_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(if (isSubmitting) "Saving..." else "Add Venue")
                }
            }
        }
    }
}

@Composable
private fun SpecializedToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSpacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = AppSpacing.sm)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun FacilityToggleItem(
    category: AccessibilityCategory,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = AppSpacing.sm)
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("toggle_${category.id}")
            )
        }
    }
}

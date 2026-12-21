package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Wc
import androidx.compose.ui.graphics.vector.ImageVector

enum class AccessibilityCategory(
    val id: String,
    val title: String,
    val shortName: String,
    val description: String,
    val icon: ImageVector
) {
    STEP_FREE(
        id = "step_free",
        title = "Step-Free Access",
        shortName = "Step-Free",
        description = "Ramps, zero-threshold doors, level sidewalks, wide automatic entrances",
        icon = Icons.AutoMirrored.Filled.Accessible
    ),
    LIFTS(
        id = "lifts",
        title = "Lifts & Elevators",
        shortName = "Lifts",
        description = "Spacious elevators, tactile buttons, audible floor call announcements",
        icon = Icons.Default.Elevator
    ),
    ACCESSIBLE_WASHROOMS(
        id = "washrooms",
        title = "Accessible Washrooms",
        shortName = "Washrooms",
        description = "Grab bars, emergency cords, roll-in wash basins, wide clearance",
        icon = Icons.Default.Wc
    ),
    SEATING(
        id = "seating",
        title = "Rest & Priority Seating",
        shortName = "Seating",
        description = "Benches at regular intervals, companion spaces, quiet sensory nooks",
        icon = Icons.Default.EventSeat
    ),
    WAYFINDING(
        id = "wayfinding",
        title = "Wayfinding & Signage",
        shortName = "Wayfinding",
        description = "High contrast visual signs, tactile floor paving, audio assistance",
        icon = Icons.Default.Explore
    );

    companion object {
        fun fromId(id: String): AccessibilityCategory? = entries.find { it.id == id }
    }
}

/**
 * 10 Primary Home Venue Categories (Phase 8).
 */
enum class VenueCategoryFilter(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    ALL("all", "All", Icons.Default.Apps),
    RESTAURANTS("restaurants", "Restaurants", Icons.Default.Restaurant),
    HOSPITALS("hospitals", "Hospitals", Icons.Default.LocalHospital),
    SHOPPING("shopping", "Shopping", Icons.Default.ShoppingBag),
    PARKS("parks", "Parks", Icons.Default.Park),
    EDUCATION("education", "Education", Icons.Default.School),
    HOTELS("hotels", "Hotels", Icons.Default.Hotel),
    TRANSPORT("transport", "Transport", Icons.Default.DirectionsTransit),
    PUBLIC_SERVICES("public_services", "Public services", Icons.Default.Public),
    ENTERTAINMENT("entertainment", "Entertainment", Icons.Default.TheaterComedy);

    fun matchesPlace(place: Place): Boolean {
        if (this == ALL) return true
        val c = place.category.lowercase()
        val desc = place.description.lowercase()
        return when (this) {
            ALL -> true
            RESTAURANTS -> c.contains("restaurant") || c.contains("food") || c.contains("cafe") || c.contains("café") || c.contains("dining") || desc.contains("food")
            HOSPITALS -> c.contains("health") || c.contains("hospital") || c.contains("medical") || c.contains("clinic")
            SHOPPING -> c.contains("market") || c.contains("arcade") || c.contains("shop") || c.contains("mall") || c.contains("plaza")
            PARKS -> c.contains("park") || c.contains("garden") || c.contains("conservatory") || c.contains("promenade") || c.contains("ghat")
            EDUCATION -> c.contains("library") || c.contains("education") || c.contains("school") || c.contains("university") || c.contains("science") || c.contains("higher ed")
            HOTELS -> c.contains("hotel") || c.contains("inn") || c.contains("lodge") || c.contains("stay")
            TRANSPORT -> c.contains("transit") || c.contains("station") || c.contains("railway") || c.contains("ferry") || c.contains("port") || c.contains("terminal") || c.contains("bus")
            PUBLIC_SERVICES -> c.contains("civic") || c.contains("public") || c.contains("municipal") || c.contains("hall") || c.contains("recreation") || c.contains("service")
            ENTERTAINMENT -> c.contains("museum") || c.contains("symphony") || c.contains("cinema") || c.contains("theater") || c.contains("cultural") || c.contains("art")
        }
    }
}

package com.example.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AppCity(
    val id: String,
    val displayName: String,
    val shortName: String,
    val regionLabel: String,
    val centerLat: Double,
    val centerLng: Double,
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double,
    val sampleDataDisclaimer: String
)

object SupportedCities {
    val SAN_FRANCISCO = AppCity(
        id = "san_francisco",
        displayName = "San Francisco, CA",
        shortName = "San Francisco",
        regionLabel = "California, USA",
        centerLat = 37.7749,
        centerLng = -122.4194,
        minLat = 37.750,
        maxLat = 37.810,
        minLng = -122.465,
        maxLng = -122.385,
        sampleDataDisclaimer = "Sample San Francisco civic dataset plus community-contributed records."
    )

    val PRAYAGRAJ = AppCity(
        id = "prayagraj",
        displayName = "Prayagraj, Uttar Pradesh",
        shortName = "Prayagraj, UP",
        regionLabel = "Uttar Pradesh, India",
        centerLat = 25.4358,
        centerLng = 81.8463,
        minLat = 25.415,
        maxLat = 25.475,
        minLng = 81.810,
        maxLng = 81.900,
        sampleDataDisclaimer = "Sample Prayagraj civic dataset plus community-contributed records."
    )

    val allCities: List<AppCity> = listOf(SAN_FRANCISCO, PRAYAGRAJ)

    fun byId(id: String?): AppCity = allCities.find { it.id == id } ?: SAN_FRANCISCO

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double? {
        if (!lat1.isFinite() || !lng1.isFinite() || !lat2.isFinite() || !lng2.isFinite()) return null
        if ((lat1 == 0.0 && lng1 == 0.0) || (lat2 == 0.0 && lng2 == 0.0)) return null
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun inferCityId(lat: Double, lng: Double): String {
        return if (lat in 24.0..27.0 && lng in 80.0..84.0) PRAYAGRAJ.id else SAN_FRANCISCO.id
    }

    fun formatDistance(km: Double?): String? {
        if (km == null || !km.isFinite()) return null
        return if (km < 1.0) {
            val meters = (km * 1000).toInt().coerceAtLeast(50)
            "$meters m"
        } else {
            String.format(java.util.Locale.US, "%.1f km", km)
        }
    }
}

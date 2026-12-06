package com.example.domain.usecase

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class QiblaResult(
    val bearingDegrees: Int,
    val exactBearing: Double,
    val compassDirection: String,
    val isAtKaaba: Boolean,
    val distanceKm: Double
)

object QiblaCalculator {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0

    private val COMPASS_16 = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW"
    )

    fun calculate(latitude: Double, longitude: Double): QiblaResult {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLat = lat2 - lat1
        val dLon = lon2 - lon1

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * asin(sqrt(a).coerceIn(0.0, 1.0))
        val distanceKm = EARTH_RADIUS_KM * c

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val rawDeg = (atan2(y, x) * 180.0 / PI + 360.0) % 360.0
        val rounded = rawDeg.roundToInt() % 360
        val dirIndex = (((rawDeg + 11.25) / 22.5).toInt()) % 16

        return QiblaResult(
            bearingDegrees = rounded,
            exactBearing = rawDeg,
            compassDirection = COMPASS_16[dirIndex],
            isAtKaaba = distanceKm <= 1.0,
            distanceKm = distanceKm
        )
    }
}

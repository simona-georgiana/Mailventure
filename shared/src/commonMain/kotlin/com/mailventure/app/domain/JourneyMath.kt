package com.mailventure.app.domain

import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure journey calculations shared by every platform.
 *
 * The simulation is intentionally story-like: real distances are combined
 * with transport speed, handling time, personality and adventure level to
 * produce a believable but app-friendly duration.
 */
object JourneyMath {

    private const val EARTH_RADIUS_KM = 6371.0
    private const val MIN_DURATION_MILLIS = 30L * 60L * 1000L
    private const val MAX_DURATION_MILLIS = 30L * 24L * 60L * 60L * 1000L

    fun distanceKm(from: City, to: City): Double = distanceKm(
        fromLatitude = from.latitude,
        fromLongitude = from.longitude,
        toLatitude = to.latitude,
        toLongitude = to.longitude,
    )

    fun distanceKm(
        fromLatitude: Double,
        fromLongitude: Double,
        toLatitude: Double,
        toLongitude: Double,
    ): Double {
        val lat1 = fromLatitude * PI / 180.0
        val lat2 = toLatitude * PI / 180.0
        val deltaLat = (toLatitude - fromLatitude) * PI / 180.0
        val deltaLon = (toLongitude - fromLongitude) * PI / 180.0

        val a = sin(deltaLat / 2.0).pow(2) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun estimatedDurationMillis(
        distanceKm: Double,
        transport: Transport,
        personality: Personality,
        adventureLevel: AdventureLevel,
    ): Long {
        val travelHours = distanceKm / transport.speedKmPerHour
        val totalHours = (travelHours + transport.handlingHours) *
            personality.durationFactor *
            adventureLevel.durationFactor
        val millis = (totalHours * 3_600_000.0).toLong()
        return millis.coerceIn(MIN_DURATION_MILLIS, MAX_DURATION_MILLIS)
    }

    fun estimatedDurationMillis(
        origin: City,
        destination: City,
        transport: Transport,
        personality: Personality,
        adventureLevel: AdventureLevel,
    ): Long = estimatedDurationMillis(
        distanceKm = distanceKm(origin, destination),
        transport = transport,
        personality = personality,
        adventureLevel = adventureLevel,
    )
}

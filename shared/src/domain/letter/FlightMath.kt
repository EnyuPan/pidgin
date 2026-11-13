package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/*
 * How far a pigeon flies and how long it takes. Pure functions shared by the sending use
 * case and the Seal screen's "When should it land?" estimate.
 */

const val PIGEON_SPEED_KMH = 80.0
val MINIMUM_FLIGHT: Duration = 1.hours
private const val EARTH_RADIUS_KM = 6371.0

/** Great-circle distance between two places, in kilometres. */
fun distanceKm(from: Place, to: Place): Double {
    val lat1 = from.latitude * PI / 180
    val lat2 = to.latitude * PI / 180
    val deltaLat = lat2 - lat1
    val deltaLon = (to.longitude - from.longitude) * PI / 180
    val haversine = sin(deltaLat / 2) * sin(deltaLat / 2) +
        cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
    return 2 * EARTH_RADIUS_KM * asin(sqrt(haversine.coerceIn(0.0, 1.0)))
}

/**
 * How far along its flight a letter is at [now]: 0 on the windowsill, 1 on arrival.
 * Pure, so the Sky can place the pigeon mid-air and tests can pin the arithmetic.
 */
fun flightProgress(sentAt: Instant, arrivesAt: Instant, now: Instant): Double {
    val total = arrivesAt - sentAt
    if (total <= Duration.ZERO) return 1.0
    return ((now - sentAt) / total).coerceIn(0.0, 1.0)
}

/** How long a pigeon takes between two places, never less than [MINIMUM_FLIGHT]. */
fun pigeonFlightTime(from: Place, to: Place): Duration =
    maxOf((distanceKm(from, to) / PIGEON_SPEED_KMH).hours, MINIMUM_FLIGHT)

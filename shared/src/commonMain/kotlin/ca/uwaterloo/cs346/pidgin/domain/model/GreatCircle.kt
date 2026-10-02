package ca.uwaterloo.cs346.pidgin.domain.model

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Geometry on the globe. A pigeon flies the shortest path, which is a great circle. */
object GreatCircle {
    private const val EARTH_RADIUS_KM = 6371.0

    /** Haversine distance between two places in kilometres. */
    fun distanceKm(from: Place, to: Place): Double {
        val lat1 = from.latitude.toRadians()
        val lat2 = to.latitude.toRadians()
        val dLat = lat2 - lat1
        val dLon = (to.longitude - from.longitude).toRadians()
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * The point a [fraction] of the way along the great circle from [from] to [to], as
     * (latitude, longitude) in degrees.
     */
    fun interpolate(from: Place, to: Place, fraction: Double): Pair<Double, Double> {
        val lat1 = from.latitude.toRadians()
        val lon1 = from.longitude.toRadians()
        val lat2 = to.latitude.toRadians()
        val lon2 = to.longitude.toRadians()
        val angular = distanceKm(from, to) / EARTH_RADIUS_KM
        if (angular < 1e-9) return from.latitude to from.longitude

        val a = sin((1 - fraction) * angular) / sin(angular)
        val b = sin(fraction * angular) / sin(angular)
        val x = a * cos(lat1) * cos(lon1) + b * cos(lat2) * cos(lon2)
        val y = a * cos(lat1) * sin(lon1) + b * cos(lat2) * sin(lon2)
        val z = a * sin(lat1) + b * sin(lat2)
        val lat = atan2(z, sqrt(x * x + y * y))
        val lon = atan2(y, x)
        return lat.toDegrees() to lon.toDegrees()
    }
}

fun Double.toRadians(): Double = this * PI / 180

fun Double.toDegrees(): Double = this * 180 / PI

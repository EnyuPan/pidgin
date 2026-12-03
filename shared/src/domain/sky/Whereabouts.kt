package ca.uwaterloo.cs346.pidgin.domain.sky

import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.distanceKm
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import kotlin.math.round

data class Coordinates(val latitude: Double, val longitude: Double)

/** Where the device roughly is, or null when it cannot or may not say. */
fun interface LocationSource {
    suspend fun approximate(): Coordinates?

    /** False where the platform has no location service at all, so the UI can skip asking. */
    val canLocate: Boolean get() = true
}

/**
 * Turns a device position into a public place, the way Find My's "approximate location"
 * does: the position snaps to a coarse grid (about 10 km), and takes the name of the
 * nearest city. A skywriting never carries anyone's exact position.
 */
object ApproximatePlaces {
    const val GRID_DEGREES = 0.1
    const val SAME_CITY_KM = 40.0

    fun near(position: Coordinates, cities: List<Place> = letterPlaces): Place {
        val latitude = snap(position.latitude)
        val longitude = snap(position.longitude)
        val here = Place("", "", "", latitude, longitude)
        val city = cities.minBy { distanceKm(it, here) }
        val name = if (distanceKm(city, here) <= SAME_CITY_KM) city.name else "Near ${city.name}"
        return Place(
            id = "geo:$latitude,$longitude",
            name = name,
            country = city.country,
            latitude = latitude,
            longitude = longitude
        )
    }

    /** The city from [cities] closest to [position]: a home city is always one of the list. */
    fun nearestCity(position: Coordinates, cities: List<Place> = letterPlaces): Place =
        cities.minBy { distanceKm(it, Place("", "", "", position.latitude, position.longitude)) }

    private fun snap(degrees: Double): Double = round(degrees / GRID_DEGREES) / 10.0
}

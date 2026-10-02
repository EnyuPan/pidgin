package ca.uwaterloo.cs346.pidgin.domain.model

/**
 * A city a pigeon can fly from or to. Places are city-level on purpose: Pidgin never
 * stores or shows an exact location.
 */
data class Place(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

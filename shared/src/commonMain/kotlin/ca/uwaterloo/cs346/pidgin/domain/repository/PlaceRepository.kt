package ca.uwaterloo.cs346.pidgin.domain.repository

import ca.uwaterloo.cs346.pidgin.domain.model.Place

/** Cities users can live in or send letters to. */
interface PlaceRepository {
    suspend fun places(): List<Place>
}

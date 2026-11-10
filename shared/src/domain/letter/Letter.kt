package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.time.Instant

data class Place(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

data class Letter(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderHandle: String,
    val recipientId: String,
    val recipientName: String,
    val recipientHandle: String,
    val body: String,
    val writtenAt: Instant,
    val sentAt: Instant,
    val arrivesAt: Instant,
    val origin: Place,
    val destination: Place,
    val distanceKm: Double,
    val readAt: Instant? = null
) {
    val isUnread: Boolean
        get() = readAt == null
}

interface LetterRepository {
    suspend fun send(letter: Letter): Letter
    suspend fun sentBy(profileId: String): List<Letter>
    suspend fun receivedBy(profileId: String, now: Instant): List<Letter>
    suspend fun markRead(letterId: String, profileId: String, readAt: Instant)
}

val letterPlaces = listOf(
    Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
    Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
    Place("montreal", "Montreal", "Canada", 45.5019, -73.5674),
    Place("new-york", "New York", "United States", 40.7128, -74.0060),
    Place("london", "London", "United Kingdom", 51.5072, -0.1276),
    Place("tokyo", "Tokyo", "Japan", 35.6762, 139.6503),
    Place("sydney", "Sydney", "Australia", -33.8688, 151.2093)
)

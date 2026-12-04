package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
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
    val readAt: Instant? = null,
    val stationery: Stationery = Stationery.Default,
    /** A recording of the sender's voice tucked in with the letter, if they made one. */
    val voiceMemo: EnclosedVoiceMemo? = null,
    /** The recipient's skywriting this letter answers, if it was written from the Sky. */
    val inReplyTo: SkywritingQuote? = null
) {
    val isUnread: Boolean
        get() = readAt == null
}

/**
 * The skywriting a letter replies to, as its recipient sees it quoted on arrival:
 * "In reply to your skywriting over Toronto".
 */
data class SkywritingQuote(val skyLetterId: String, val body: String, val placeName: String)

interface LetterRepository {
    suspend fun send(letter: Letter): Letter
    suspend fun sentBy(profileId: String): List<Letter>
    suspend fun receivedBy(profileId: String, now: Instant): List<Letter>
    suspend fun markRead(letterId: String, profileId: String, readAt: Instant)
}

/** The built-in place with this id, or null when [id] is null or unknown. */
fun placeById(id: String?): Place? = letterPlaces.firstOrNull { it.id == id }

val letterPlaces = listOf(
    Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
    Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
    Place("montreal", "Montreal", "Canada", 45.5019, -73.5674),
    Place("ottawa", "Ottawa", "Canada", 45.4215, -75.6972),
    Place("vancouver", "Vancouver", "Canada", 49.2827, -123.1207),
    Place("calgary", "Calgary", "Canada", 51.0447, -114.0719),
    Place("winnipeg", "Winnipeg", "Canada", 49.8954, -97.1385),
    Place("halifax", "Halifax", "Canada", 44.6488, -63.5752),
    Place("new-york", "New York", "United States", 40.7128, -74.0060),
    Place("chicago", "Chicago", "United States", 41.8781, -87.6298),
    Place("seattle", "Seattle", "United States", 47.6062, -122.3321),
    Place("san-francisco", "San Francisco", "United States", 37.7749, -122.4194),
    Place("austin", "Austin", "United States", 30.2672, -97.7431),
    Place("mexico-city", "Mexico City", "Mexico", 19.4326, -99.1332),
    Place("london", "London", "United Kingdom", 51.5072, -0.1276),
    Place("tokyo", "Tokyo", "Japan", 35.6762, 139.6503),
    Place("sydney", "Sydney", "Australia", -33.8688, 151.2093)
)

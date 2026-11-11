package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class LetterUseCases(
    private val letters: LetterRepository,
    private val profiles: ProfileUseCases,
    private val clock: LetterClock
) {
    fun now(): Instant = clock.now()

    suspend fun sent(): List<Letter> {
        val sender = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        return letters.sentBy(sender.id)
    }

    suspend fun received(): List<Letter> {
        val recipient = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        return letters.receivedBy(recipient.id, clock.now())
    }

    suspend fun markRead(letterId: String): Instant {
        require(letterId.isNotBlank()) { "A letter must be selected." }
        val recipient = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        val readAt = clock.now()
        letters.markRead(letterId, recipient.id, readAt)
        return readAt
    }

    /** Possible recipients whose username starts with what was typed so far. */
    suspend fun searchRecipients(query: String) = profiles.searchByHandle(query)

    suspend fun send(
        recipientHandle: String,
        body: String,
        origin: Place,
        destination: Place
    ): Letter {
        require(body.isNotBlank()) { "A letter needs some words." }
        val sender = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        val recipient = checkNotNull(profiles.findByHandle(recipientHandle)) {
            "No Pidgin user has that username."
        }

        val now = clock.now()
        val distance = distanceKm(origin, destination)
        val flightTime = maxOf((distance / PIGEON_SPEED_KMH).hours, MINIMUM_FLIGHT)
        return letters.send(
            Letter(
                id = "",
                senderId = sender.id,
                senderName = sender.displayName,
                senderHandle = sender.handle,
                recipientId = recipient.id,
                recipientName = recipient.displayName,
                recipientHandle = recipient.handle,
                body = body.trim(),
                writtenAt = now,
                sentAt = now,
                arrivesAt = now + flightTime,
                origin = origin,
                destination = destination,
                distanceKm = distance
            )
        )
    }

    private fun distanceKm(from: Place, to: Place): Double {
        val lat1 = from.latitude * PI / 180
        val lat2 = to.latitude * PI / 180
        val deltaLat = lat2 - lat1
        val deltaLon = (to.longitude - from.longitude) * PI / 180
        val haversine = sin(deltaLat / 2) * sin(deltaLat / 2) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(haversine.coerceIn(0.0, 1.0)))
    }

    private companion object {
        const val EARTH_RADIUS_KM = 6371.0
        const val PIGEON_SPEED_KMH = 80.0
        val MINIMUM_FLIGHT = 1.hours
    }
}

fun interface LetterClock {
    fun now(): Instant
}

package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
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
        val flightTime = pigeonFlightTime(origin, destination)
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
}

fun interface LetterClock {
    fun now(): Instant
}

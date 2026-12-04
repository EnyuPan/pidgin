package ca.uwaterloo.cs346.pidgin.domain.letter

import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileUseCases
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import kotlin.time.Instant

class LetterUseCases(
    private val letters: LetterRepository,
    private val profiles: ProfileUseCases,
    private val clock: LetterClock,
    private val voiceMemos: VoiceMemoRepository,
    val maxInFlight: Int = MAX_IN_FLIGHT_PIGEONS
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
        destination: Place,
        stationery: Stationery = Stationery.Default,
        landing: Landing = Landing.PigeonSpeed,
        voiceMemo: VoiceMemo? = null,
        inReplyTo: SkyLetter? = null
    ): Letter {
        require(body.isNotBlank()) { "A letter needs some words." }
        val sender = checkNotNull(profiles.myProfile()) { "Set up your dovecote first." }
        val recipient = checkNotNull(profiles.findByHandle(recipientHandle)) {
            "No Pidgin user has that username."
        }
        // A letter only answers a skywriting when it goes to that skywriting's author:
        // if the writer chose someone else at sealing time, it is an ordinary letter.
        val quote = inReplyTo
            ?.takeIf { it.authorId == recipient.id && it.authorId != sender.id }
            ?.let { SkywritingQuote(it.id, it.body, it.place.name) }

        val inFlightCount = sent().count { it.arrivesAt > clock.now() }
        check(inFlightCount < maxInFlight) {
            PIGEONS_IN_FLIGHT_LIMIT_MESSAGE
        }

        // The recording goes up first, so a letter never points at audio that is not there.
        val enclosed = voiceMemo?.let {
            EnclosedVoiceMemo(voiceMemos.upload(sender.id, it), it.durationMillis)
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
                arrivesAt = landingTime(now, flightTime, landing),
                origin = origin,
                destination = destination,
                distanceKm = distance,
                stationery = stationery,
                voiceMemo = enclosed,
                inReplyTo = quote
            )
        )
    }

    companion object {
        const val MAX_IN_FLIGHT_PIGEONS = 3
        const val PIGEONS_IN_FLIGHT_LIMIT_MESSAGE =
            "All your pigeons are in flight. Wait for them to return."
    }
}

fun interface LetterClock {
    fun now(): Instant
}

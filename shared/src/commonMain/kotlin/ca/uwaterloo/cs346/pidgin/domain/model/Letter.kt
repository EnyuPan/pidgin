package ca.uwaterloo.cs346.pidgin.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

enum class LetterDirection { SENT, RECEIVED }

/**
 * A sealed letter. Sealed letters never change; only [openedAt] is filled in later.
 *
 * A letter to yourself is a single [LetterDirection.SENT] letter with [toSelf] set: it
 * shows as in flight until it lands, then as received.
 */
data class Letter(
    val id: String,
    val direction: LetterDirection,
    /** The other person: the recipient of a sent letter, the sender of a received one. */
    val correspondentName: String,
    val correspondentHandle: String?,
    val origin: Place,
    val destination: Place,
    val body: String,
    val writtenAt: Instant,
    val sentAt: Instant,
    val arrivesAt: Instant,
    val distanceKm: Double,
    val openedAt: Instant? = null,
    val toSelf: Boolean = false
) {
    fun hasLanded(now: Instant): Boolean = now >= arrivesAt

    /** Lands in your own Desk, either from someone else or from your past self. */
    val isIncoming: Boolean get() = direction == LetterDirection.RECEIVED || toSelf

    val isOpened: Boolean get() = openedAt != null

    /** How far along its flight the pigeon is, from 0 (just left) to 1 (landed). */
    fun progress(now: Instant): Double {
        val total = arrivesAt - sentAt
        if (total <= Duration.ZERO) return 1.0
        return ((now - sentAt) / total).coerceIn(0.0, 1.0)
    }
}

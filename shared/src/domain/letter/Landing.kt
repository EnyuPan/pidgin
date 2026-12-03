package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * When the sender wants a letter to land. [PigeonSpeed] lands as soon as the pigeon can
 * fly there; the others hold the letter back until at least [wait] has passed.
 */
enum class Landing(val label: String, val wait: Duration?) {
    PigeonSpeed("Pigeon speed", null),
    NextWeek("In a week", 7.days),
    NextMonth("In a month", 30.days),
    NextYear("In a year", 365.days)
}

/**
 * When a letter sent at [now] lands. A letter can never land before the pigeon could
 * physically get there, so the later of the [flight] time and the chosen [landing] wait wins.
 */
fun landingTime(now: Instant, flight: Duration, landing: Landing): Instant =
    now + maxOf(flight, landing.wait ?: Duration.ZERO)

/**
 * Whether the pigeon carrying this letter is still in the air at [now]. A pigeon is only
 * busy for the flight itself: a letter held back to land later doesn't keep it away.
 */
fun Letter.pigeonFlying(now: Instant): Boolean =
    now < sentAt + pigeonFlightTime(origin, destination)

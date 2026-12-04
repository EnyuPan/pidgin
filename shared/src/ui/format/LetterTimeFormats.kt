package ca.uwaterloo.cs346.pidgin.ui.format

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The letter-like phrases about a pigeon's flight: when a letter lands, when one landed,
 * how long a flight takes. Pure functions of their inputs, so they are easy to unit test.
 */
object LetterTimeFormats {
    /** "Lands within the hour", "Lands in 4 hours", "Lands tomorrow", "Lands in 3 days". */
    fun lands(now: Instant, arrivesAt: Instant): String {
        val left = arrivesAt - now
        return when {
            left <= 1.hours -> "Lands within the hour"
            left < 2.hours -> "Lands in about an hour"
            left < 1.days -> "Lands in ${left.inWholeHours} hours"
            left < 2.days -> "Lands tomorrow"
            // Rounded to the nearest day, so a letter held for a week reads "7 days", not "6".
            else -> "Lands in ${(left + 12.hours).inWholeDays} days"
        }
    }

    /** "Landed just now", "Landed 3 hours ago", "Landed yesterday", "Landed 5 days ago". */
    fun landed(now: Instant, arrivedAt: Instant): String {
        val ago = now - arrivedAt
        return when {
            ago < 1.hours -> "Landed just now"
            ago < 2.hours -> "Landed an hour ago"
            ago < 1.days -> "Landed ${ago.inWholeHours} hours ago"
            ago < 2.days -> "Landed yesterday"
            else -> "Landed ${ago.inWholeDays} days ago"
        }
    }

    /** "about an hour", "about 7 hours", "about 3 days" — how long a flight takes. */
    fun flight(duration: Duration): String = when {
        duration < 2.hours -> "about an hour"
        duration < 1.days -> "about ${duration.inWholeHours} hours"
        duration < 2.days -> "about a day"
        else -> "about ${duration.inWholeDays} days"
    }

    /**
     * "Lands Wed, Dec 9", or "Lands Wed, Dec 9, 2027" when it lands in another year than
     * [now]'s. Dates are read in [zone].
     */
    fun landsOn(now: Instant, arrivesAt: Instant, zone: TimeZone): String {
        val date = arrivesAt.toLocalDateTime(zone).date
        val day = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        val year = if (date.year == now.toLocalDateTime(zone).year) "" else ", ${date.year}"
        return "Lands $day, $month ${date.day}$year"
    }

    /** "412 words", "1 word", "No words yet". */
    fun wordCount(body: String): String {
        val words = body.split(Regex("\\s+")).count { it.isNotBlank() }
        return when (words) {
            0 -> "No words yet"
            1 -> "1 word"
            else -> "$words words"
        }
    }
}

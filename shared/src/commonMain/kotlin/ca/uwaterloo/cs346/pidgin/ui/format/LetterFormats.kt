package ca.uwaterloo.cs346.pidgin.ui.format

import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.periodUntil
import kotlinx.datetime.toLocalDateTime

/**
 * Turns dates and distances into the warm, letter-like phrases the wireframes use. These
 * are pure functions of their inputs, so they are easy to unit test.
 */
object LetterFormats {
    /** "Friday, the 11th of September" */
    fun scriptDate(date: LocalDate): String =
        "${dayName(date.dayOfWeek)}, the ${ordinal(date.day)} of ${monthName(date.month)}"

    /** "11 September 2026" */
    fun stampDate(date: LocalDate): String = "${date.day} ${monthName(date.month)} ${date.year}"

    /** "5 Sep 2026" */
    fun shortStampDate(date: LocalDate): String =
        "${date.day} ${monthName(date.month).take(3)} ${date.year}"

    fun greeting(time: LocalTime): String = when (time.hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    /** "Lands tomorrow morning", "Lands Tuesday, 3 days to go", ... */
    fun landsIn(arrivesAt: Instant, now: Instant, zone: TimeZone): String {
        val remaining = arrivesAt - now
        if (remaining.inWholeMinutes < 60) return "Lands within the hour"
        val arrival = arrivesAt.toLocalDateTime(zone)
        val days = now.toLocalDateTime(zone).date.daysUntil(arrival.date)
        return when {
            days == 0 -> "Lands in ${plural(remaining.inWholeHours, "hour")}"
            days == 1 -> "Lands tomorrow ${partOfDay(arrival.time)}"
            days < 7 -> "Lands ${dayName(arrival.dayOfWeek)}, $days days to go"
            days < 60 -> "Lands ${arrival.day} ${monthName(arrival.month)}, $days days to go"
            else -> "Lands ${stampDate(arrival.date)}"
        }
    }

    /** "Landed this morning", "Landed yesterday", "Landed last week", ... */
    fun landedAgo(arrivedAt: Instant, now: Instant, zone: TimeZone): String {
        val arrival = arrivedAt.toLocalDateTime(zone)
        val days = arrival.date.daysUntil(now.toLocalDateTime(zone).date)
        return when {
            days <= 0 -> "Landed this ${partOfDay(arrival.time)}"
            days == 1 -> "Landed yesterday"
            days < 7 -> "Landed $days days ago"
            days < 14 -> "Landed last week"
            else -> "Landed ${stampDate(arrival.date)}"
        }
    }

    /** "Written 6 days ago.", "Written 2 years ago." */
    fun writtenAgo(writtenAt: Instant, now: Instant, zone: TimeZone): String {
        val period = writtenAt.toLocalDateTime(zone).date
            .periodUntil(now.toLocalDateTime(zone).date)
        val ago = when {
            period.years > 0 -> "${plural(period.years.toLong(), "year")} ago"
            period.months > 0 -> "${plural(period.months.toLong(), "month")} ago"
            period.days > 1 -> "${period.days} days ago"
            period.days == 1 -> "yesterday"
            else -> "today"
        }
        return "Written $ago."
    }

    /** How long a flight takes: "5 days", "7 hours", "1 hour". */
    fun flightLength(duration: Duration): String {
        val hours = (duration.inWholeMinutes / 60.0).roundToLong()
        return when {
            hours < 1 -> "within the hour"
            hours < 36 -> plural(hours, "hour")
            else -> plural((hours / 24.0).roundToLong(), "day")
        }
    }

    /** "5,700 km". Long distances are rounded; nobody needs a pigeon's exact mileage. */
    fun distance(km: Double): String {
        val rounded = if (km >= 1000) (km / 100).roundToLong() * 100 else km.roundToLong()
        return "${withThousandsSeparator(rounded)} km"
    }

    fun partOfDay(time: LocalTime): String = when (time.hour) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..20 -> "evening"
        else -> "night"
    }

    fun ordinal(day: Int): String {
        val suffix = if (day in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }

    private fun dayName(day: DayOfWeek): String = day.name.lowercase().replaceFirstChar {
        it.uppercase()
    }

    private fun monthName(month: Month): String = month.name.lowercase().replaceFirstChar {
        it.uppercase()
    }

    private fun withThousandsSeparator(value: Long): String =
        value.toString().reversed().chunked(3).joinToString(",").reversed()

    private fun plural(count: Long, unit: String) = if (count ==
        1L
    ) {
        "1 $unit"
    } else {
        "$count ${unit}s"
    }
}

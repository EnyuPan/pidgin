package ca.uwaterloo.cs346.pidgin.ui.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

/**
 * The letter-like phrases at the top of the Desk. Pure functions of their inputs, so they
 * are easy to unit test.
 */
object DeskFormats {
    /** "Friday, the 11th of September" */
    fun scriptDate(date: LocalDate): String =
        "${dayName(date.dayOfWeek)}, the ${ordinal(date.day)} of ${monthName(date.month)}"

    /** "Good morning", "Good afternoon" or "Good evening". */
    fun greeting(time: LocalTime): String = when (time.hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    /** "5 Sept 2026" — the short date on a postmark. */
    fun stampDate(date: LocalDate): String {
        val month = when (date.month) {
            Month.SEPTEMBER -> "Sept"
            else -> monthName(date.month).take(3)
        }
        return "${date.day} $month ${date.year}"
    }

    /** 1st, 2nd, 3rd, 4th, ... 11th, 12th, 13th, ... 21st. */
    fun ordinal(day: Int): String {
        val suffix = if (day % 100 in 11..13) {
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

    fun remainingPigeons(remaining: Int): String = when (remaining) {
        1 -> "1 pigeon available"
        else -> "$remaining pigeons available"
    }

    private fun dayName(day: DayOfWeek): String = day.name.lowercase().replaceFirstChar {
        it.uppercase()
    }

    private fun monthName(month: Month): String = month.name.lowercase().replaceFirstChar {
        it.uppercase()
    }
}

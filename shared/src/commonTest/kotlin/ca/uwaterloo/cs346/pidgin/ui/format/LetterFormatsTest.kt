package ca.uwaterloo.cs346.pidgin.ui.format

import ca.uwaterloo.cs346.pidgin.fakes.TestData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

class LetterFormatsTest {
    private val zone = TestData.zone

    /** Friday 11 September 2026, 9:00 local. */
    private val now = TestData.now

    private fun at(date: String, time: String): Instant =
        LocalDate.parse(date).atTime(LocalTime.parse(time)).toInstant(zone)

    @Test
    fun scriptDateReadsLikeTheWireframe() {
        assertEquals(
            "Friday, the 11th of September",
            LetterFormats.scriptDate(LocalDate(2026, 9, 11))
        )
        assertEquals(
            "Tuesday, the 1st of September",
            LetterFormats.scriptDate(LocalDate(2026, 9, 1))
        )
        assertEquals(
            "Saturday, the 12th of September",
            LetterFormats.scriptDate(LocalDate(2026, 9, 12))
        )
        assertEquals(
            "Wednesday, the 23rd of September",
            LetterFormats.scriptDate(LocalDate(2026, 9, 23))
        )
    }

    @Test
    fun stampDates() {
        assertEquals("11 September 2026", LetterFormats.stampDate(LocalDate(2026, 9, 11)))
        assertEquals("5 Sep 2026", LetterFormats.shortStampDate(LocalDate(2026, 9, 5)))
    }

    @Test
    fun greetingFollowsTheTimeOfDay() {
        assertEquals("Good morning", LetterFormats.greeting(LocalTime(9, 0)))
        assertEquals("Good afternoon", LetterFormats.greeting(LocalTime(14, 0)))
        assertEquals("Good evening", LetterFormats.greeting(LocalTime(22, 0)))
    }

    @Test
    fun landsIn() {
        assertEquals(
            "Lands within the hour",
            LetterFormats.landsIn(now.plus(20.minutes), now, zone)
        )
        assertEquals(
            "Lands in 5 hours",
            LetterFormats.landsIn(now.plus(5.hours), now, zone)
        )
        assertEquals(
            "Lands tomorrow morning",
            LetterFormats.landsIn(at("2026-09-12", "08:00"), now, zone)
        )
        assertEquals(
            "Lands Tuesday, 4 days to go",
            LetterFormats.landsIn(at("2026-09-15", "09:00"), now, zone)
        )
        assertEquals(
            "Lands 1 October, 20 days to go",
            LetterFormats.landsIn(at("2026-10-01", "09:00"), now, zone)
        )
        assertEquals(
            "Lands 11 September 2031",
            LetterFormats.landsIn(at("2031-09-11", "09:00"), now, zone)
        )
    }

    @Test
    fun landedAgo() {
        assertEquals(
            "Landed this morning",
            LetterFormats.landedAgo(at("2026-09-11", "07:30"), now, zone)
        )
        assertEquals(
            "Landed yesterday",
            LetterFormats.landedAgo(at("2026-09-10", "15:00"), now, zone)
        )
        assertEquals(
            "Landed 3 days ago",
            LetterFormats.landedAgo(at("2026-09-08", "15:00"), now, zone)
        )
        assertEquals(
            "Landed last week",
            LetterFormats.landedAgo(at("2026-09-02", "15:00"), now, zone)
        )
    }

    @Test
    fun writtenAgo() {
        assertEquals("Written today.", LetterFormats.writtenAgo(now, now, zone))
        assertEquals(
            "Written 6 days ago.",
            LetterFormats.writtenAgo(now.minus(6.days), now, zone)
        )
        assertEquals(
            "Written 2 years ago.",
            LetterFormats.writtenAgo(at("2024-09-01", "12:00"), now, zone)
        )
    }

    @Test
    fun flightLengthsAndDistances() {
        assertEquals("1 hour", LetterFormats.flightLength(65.minutes))
        assertEquals("20 hours", LetterFormats.flightLength(20.hours))
        assertEquals("5 days", LetterFormats.flightLength(130.hours))
        assertEquals("5,700 km", LetterFormats.distance(5_712.0))
        assertEquals("344 km", LetterFormats.distance(343.6))
    }
}

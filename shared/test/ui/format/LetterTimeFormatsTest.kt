package ca.uwaterloo.cs346.pidgin.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class LetterTimeFormatsTest {
    private val now = Instant.parse("2026-11-11T12:00:00Z")

    @Test
    fun `lands reads like a letter`() {
        assertEquals("Lands within the hour", LetterTimeFormats.lands(now, now + 30.minutes))
        assertEquals("Lands in 4 hours", LetterTimeFormats.lands(now, now + 4.hours))
        assertEquals("Lands tomorrow", LetterTimeFormats.lands(now, now + 30.hours))
        assertEquals("Lands in 3 days", LetterTimeFormats.lands(now, now + 3.days))
        assertEquals("Lands in about an hour", LetterTimeFormats.lands(now, now + 90.minutes))
        assertEquals("Lands in 7 days", LetterTimeFormats.lands(now, now + 7.days - 1.minutes))
    }

    @Test
    fun `landed reads like a letter`() {
        assertEquals("Landed just now", LetterTimeFormats.landed(now, now - 10.minutes))
        assertEquals("Landed an hour ago", LetterTimeFormats.landed(now, now - 90.minutes))
        assertEquals("Landed 5 hours ago", LetterTimeFormats.landed(now, now - 5.hours))
        assertEquals("Landed yesterday", LetterTimeFormats.landed(now, now - 30.hours))
        assertEquals("Landed 5 days ago", LetterTimeFormats.landed(now, now - 5.days))
    }

    @Test
    fun `flight lengths read like a letter`() {
        assertEquals("about an hour", LetterTimeFormats.flight(1.hours))
        assertEquals("about an hour", LetterTimeFormats.flight(90.minutes))
        assertEquals("about 7 hours", LetterTimeFormats.flight(7.hours))
        assertEquals("about a day", LetterTimeFormats.flight(30.hours))
        assertEquals("about 5 days", LetterTimeFormats.flight(5.days))
    }

    @Test
    fun `landing dates read like a letter and add the year when it differs`() {
        val now = Instant.parse("2026-12-02T12:00:00Z")
        assertEquals(
            "Lands Wed, Dec 9",
            LetterTimeFormats.landsOn(now, now + 7.days, TimeZone.UTC)
        )
        assertEquals(
            "Lands Thu, Dec 2, 2027",
            LetterTimeFormats.landsOn(now, now + 365.days, TimeZone.UTC)
        )
    }

    @Test
    fun `word counts read like a letter`() {
        assertEquals("No words yet", LetterTimeFormats.wordCount("   "))
        assertEquals("1 word", LetterTimeFormats.wordCount("Dear"))
        assertEquals("3 words", LetterTimeFormats.wordCount("Dear  Min-ji,\nhello"))
    }
}

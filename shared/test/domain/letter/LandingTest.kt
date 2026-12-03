package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class LandingTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `pigeon speed lands when the flight ends`() {
        assertEquals(now + 5.hours, landingTime(now, 5.hours, Landing.PigeonSpeed))
    }

    @Test
    fun `a wait longer than the flight wins`() {
        assertEquals(now + 7.days, landingTime(now, 5.hours, Landing.NextWeek))
        assertEquals(now + 365.days, landingTime(now, 3.days, Landing.NextYear))
    }

    @Test
    fun `a wait shorter than the flight lands with the flight`() {
        assertEquals(now + 10.days, landingTime(now, 10.days, Landing.NextWeek))
    }
}

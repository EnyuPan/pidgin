package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FlightMathTest {
    private val sent = Instant.parse("2026-11-12T08:00:00Z")
    private val lands = sent + 10.hours

    @Test
    fun `progress runs from the windowsill to arrival`() {
        assertEquals(0.0, flightProgress(sent, lands, sent))
        assertEquals(0.25, flightProgress(sent, lands, sent + 2.5.hours))
        assertEquals(1.0, flightProgress(sent, lands, lands))
    }

    @Test
    fun `progress never runs before sending or past landing`() {
        assertEquals(0.0, flightProgress(sent, lands, sent - 1.hours))
        assertEquals(1.0, flightProgress(sent, lands, lands + 5.hours))
    }

    @Test
    fun `a flight with no duration has already landed`() {
        assertEquals(1.0, flightProgress(sent, sent, sent))
    }

    @Test
    fun `flight time never drops below the minimum`() {
        val waterloo = letterPlaces.first { it.id == "waterloo" }

        assertEquals(MINIMUM_FLIGHT, pigeonFlightTime(waterloo, waterloo))
    }
}

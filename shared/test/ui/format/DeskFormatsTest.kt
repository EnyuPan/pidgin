package ca.uwaterloo.cs346.pidgin.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class DeskFormatsTest {
    @Test
    fun scriptDateReadsLikeTheWireframe() {
        assertEquals(
            "Friday, the 11th of September",
            DeskFormats.scriptDate(LocalDate(2026, 9, 11))
        )
        assertEquals(
            "Thursday, the 22nd of October",
            DeskFormats.scriptDate(LocalDate(2026, 10, 22))
        )
    }

    @Test
    fun stampDateReadsLikeAPostmark() {
        assertEquals("5 Sept 2026", DeskFormats.stampDate(LocalDate(2026, 9, 5)))
        assertEquals("22 Oct 2026", DeskFormats.stampDate(LocalDate(2026, 10, 22)))
        assertEquals("1 Jan 2027", DeskFormats.stampDate(LocalDate(2027, 1, 1)))
    }

    @Test
    fun ordinalsUseTheRightSuffix() {
        val days = listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 31)
        val expected = listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th") +
            listOf("21st", "22nd", "23rd", "31st")
        assertEquals(expected, days.map(DeskFormats::ordinal))
    }

    @Test
    fun greetingFollowsTheTimeOfDay() {
        assertEquals("Good morning", DeskFormats.greeting(LocalTime(9, 41)))
        assertEquals("Good afternoon", DeskFormats.greeting(LocalTime(14, 0)))
        assertEquals("Good evening", DeskFormats.greeting(LocalTime(20, 30)))
        assertEquals("Good evening", DeskFormats.greeting(LocalTime(2, 0)))
    }

    @Test
    fun remainingPigeonsReadsClearly() {
        assertEquals("3 pigeons available", DeskFormats.remainingPigeons(3))
        assertEquals("2 pigeons available", DeskFormats.remainingPigeons(2))
        assertEquals("1 pigeon available", DeskFormats.remainingPigeons(1))
        assertEquals("0 pigeons available", DeskFormats.remainingPigeons(0))
    }
}

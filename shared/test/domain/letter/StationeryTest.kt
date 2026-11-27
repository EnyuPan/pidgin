package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.test.Test
import kotlin.test.assertEquals

class StationeryTest {
    @Test
    fun `every paper round-trips through its id`() {
        LetterPaper.entries.forEach { assertEquals(it, LetterPaper.fromId(it.id)) }
    }

    @Test
    fun `every font round-trips through its id`() {
        LetterFont.entries.forEach { assertEquals(it, LetterFont.fromId(it.id)) }
    }

    @Test
    fun `unknown and missing ids fall back to plain paper and the book font`() {
        assertEquals(LetterPaper.Plain, LetterPaper.fromId("gold-leaf"))
        assertEquals(LetterPaper.Plain, LetterPaper.fromId(null))
        assertEquals(LetterFont.Garamond, LetterFont.fromId("comic"))
        assertEquals(LetterFont.Garamond, LetterFont.fromId(null))
    }

    @Test
    fun `ids are distinct`() {
        assertEquals(LetterPaper.entries.size, LetterPaper.entries.map { it.id }.toSet().size)
        assertEquals(LetterFont.entries.size, LetterFont.entries.map { it.id }.toSet().size)
    }

    @Test
    fun `the default stationery is plain paper in the book font`() {
        assertEquals(Stationery(LetterPaper.Plain, LetterFont.Garamond), Stationery.Default)
    }
}

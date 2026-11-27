package ca.uwaterloo.cs346.pidgin.domain.letter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

class LetterTemplateTest {
    private val morning = LocalDateTime(2026, 9, 11, 9, 41)
    private val evening = LocalDateTime(2026, 11, 3, 23, 5)

    @Test
    fun `stamp writes the date and time in letter style`() {
        assertEquals("11 September 2026, 9:41 AM", LetterTemplate.stamp(morning))
        assertEquals("3 November 2026, 11:05 PM", LetterTemplate.stamp(evening))
    }

    @Test
    fun `stamp handles midnight and noon`() {
        assertEquals(
            "1 January 2026, 12:00 AM",
            LetterTemplate.stamp(LocalDateTime(2026, 1, 1, 0, 0))
        )
        assertEquals(
            "1 January 2026, 12:30 PM",
            LetterTemplate.stamp(LocalDateTime(2026, 1, 1, 12, 30))
        )
    }

    @Test
    fun `prefill opens with the greeting and closes with the sign-off`() {
        val template = letterTemplates.first { it.id == "thank-you" }

        val paper = template.prefill()
        val lines = paper.lines()

        assertEquals(template.greeting, lines.first())
        assertTrue(template.opening in lines)
        assertEquals(template.closing, lines.last())
    }

    @Test
    fun `prefill leaves room to write between opening and sign-off`() {
        val template = letterTemplates.first()

        val paper = template.prefill()

        assertTrue("${template.opening}\n\n\n${template.closing}" in paper)
    }

    @Test
    fun `every built-in template has a distinct id and the card fields filled`() {
        assertEquals(letterTemplates.size, letterTemplates.map { it.id }.toSet().size)
        letterTemplates.forEach { template ->
            assertTrue(template.title.isNotBlank())
            assertTrue(template.hint.isNotBlank())
            assertTrue(template.greeting.isNotBlank())
            assertTrue(template.opening.isNotBlank())
            assertTrue(template.closing.isNotBlank())
        }
    }

    @Test
    fun `the birthday template comes on the birthday card paper`() {
        val template = letterTemplates.first { it.id == "birthday" }

        assertEquals(LetterPaper.Birthday, template.stationery.paper)
    }

    @Test
    fun `templates do not all share the same stationery`() {
        assertTrue(letterTemplates.map { it.stationery }.toSet().size > 1)
    }
}

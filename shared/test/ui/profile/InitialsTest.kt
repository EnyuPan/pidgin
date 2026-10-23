package ca.uwaterloo.cs346.pidgin.ui.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class InitialsTest {
    @Test
    fun `first and last name give two initials`() {
        assertEquals("PR", initials("priyanshi ramani"))
    }

    @Test
    fun `middle names are skipped`() {
        assertEquals("DL", initials("  David  Hu   Liu "))
    }

    @Test
    fun `single name gives one initial`() {
        assertEquals("C", initials("Cher"))
    }

    @Test
    fun `blank name gives placeholder`() {
        assertEquals("?", initials("   "))
    }
}

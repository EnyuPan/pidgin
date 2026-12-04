package ca.uwaterloo.cs346.pidgin.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceFormatsTest {
    @Test
    fun `memo lengths read like a clock`() {
        assertEquals("0:00", VoiceFormats.clock(0))
        assertEquals("0:07", VoiceFormats.clock(7_900))
        assertEquals("1:42", VoiceFormats.clock(102_000))
        assertEquals("2:00", VoiceFormats.clock(120_000))
    }
}

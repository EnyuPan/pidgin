package ca.uwaterloo.cs346.pidgin.data.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class WavTest {
    private fun ByteArray.ascii(from: Int) =
        (from until from + 4).map { this[it].toInt().toChar() }.joinToString("")

    private fun ByteArray.int32(from: Int) = (0 until 4).sumOf {
        (this[from + it].toInt() and 0xFF) shl
            (8 * it)
    }

    private fun ByteArray.int16(from: Int) =
        (this[from].toInt() and 0xFF) or ((this[from + 1].toInt() and 0xFF) shl 8)

    @Test
    fun `wraps samples in a mono 16-bit 16 kHz WAV header`() {
        val pcm = ByteArray(10) { it.toByte() }

        val wav = Wav.fromPcm16(pcm)

        assertEquals(54, wav.size)
        assertEquals("RIFF", wav.ascii(0))
        assertEquals(46, wav.int32(4))
        assertEquals("WAVE", wav.ascii(8))
        assertEquals("fmt ", wav.ascii(12))
        assertEquals(1, wav.int16(20)) // PCM
        assertEquals(1, wav.int16(22)) // Mono
        assertEquals(16_000, wav.int32(24))
        assertEquals(32_000, wav.int32(28))
        assertEquals(16, wav.int16(34))
        assertEquals("data", wav.ascii(36))
        assertEquals(10, wav.int32(40))
        assertEquals(pcm.toList(), wav.copyOfRange(44, 54).toList())
    }

    @Test
    fun `durations and limits follow the sample rate`() {
        assertEquals(1_000, Wav.durationMillis(32_000))
        assertEquals(3_840_000, Wav.maxPcmBytes(120_000))
    }
}

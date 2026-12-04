package ca.uwaterloo.cs346.pidgin.data.voice

/**
 * Voice memos are stored as WAV: raw microphone samples behind a 44-byte header. It is not
 * the smallest format, but Android and the desktop JVM can both record and play it with no
 * extra libraries, and the dictation model accepts it as is.
 *
 * Every memo is mono, 16-bit, at [SAMPLE_RATE] (speech needs no more): about 1.9 MB a minute.
 */
object Wav {
    const val SAMPLE_RATE = 16_000
    private const val CHANNELS = 1
    private const val BYTES_PER_SAMPLE = 2
    private const val BYTES_PER_SECOND = SAMPLE_RATE * CHANNELS * BYTES_PER_SAMPLE
    private const val HEADER_SIZE = 44

    /** The most microphone bytes kept for a recording of [maxMillis]. */
    fun maxPcmBytes(maxMillis: Long): Int = (maxMillis * BYTES_PER_SECOND / 1000).toInt()

    fun durationMillis(pcmBytes: Int): Long = pcmBytes * 1000L / BYTES_PER_SECOND

    /** Wraps little-endian 16-bit mono samples, as the microphone delivers them, in a WAV file. */
    fun fromPcm16(pcm: ByteArray): ByteArray {
        val wav = ByteArray(HEADER_SIZE + pcm.size)
        var at = 0
        fun ascii(text: String) = text.forEach { wav[at++] = it.code.toByte() }
        fun int32(value: Int) = repeat(4) { wav[at++] = (value shr (8 * it)).toByte() }
        fun int16(value: Int) = repeat(2) { wav[at++] = (value shr (8 * it)).toByte() }

        ascii("RIFF")
        int32(HEADER_SIZE - 8 + pcm.size)
        ascii("WAVE")
        ascii("fmt ")
        int32(16) // Size of the format block that follows.
        int16(1) // 1 = uncompressed PCM.
        int16(CHANNELS)
        int32(SAMPLE_RATE)
        int32(BYTES_PER_SECOND)
        int16(CHANNELS * BYTES_PER_SAMPLE)
        int16(BYTES_PER_SAMPLE * 8)
        ascii("data")
        int32(pcm.size)
        pcm.copyInto(wav, destinationOffset = HEADER_SIZE)
        return wav
    }
}

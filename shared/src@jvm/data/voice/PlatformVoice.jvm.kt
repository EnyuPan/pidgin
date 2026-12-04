package ca.uwaterloo.cs346.pidgin.data.voice

import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoicePlayer
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceRecorder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineEvent
import javax.sound.sampled.TargetDataLine
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

actual fun platformVoiceRecorder(maxMillis: Long): VoiceRecorder = DesktopVoiceRecorder(maxMillis)

actual fun platformVoicePlayer(): VoicePlayer = DesktopVoicePlayer()

// 16 kHz, 16-bit, mono, signed, little-endian: the same samples Android records (see Wav).
private val memoFormat = AudioFormat(Wav.SAMPLE_RATE.toFloat(), 16, 1, true, false)

/** Reads the default microphone through Java Sound and keeps the samples in memory. */
private class DesktopVoiceRecorder(maxMillis: Long) : VoiceRecorder {
    private val maxBytes = Wav.maxPcmBytes(maxMillis)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val heard = ByteArrayOutputStream()
    private var line: TargetDataLine? = null
    private var reading: Job? = null

    override suspend fun start() {
        check(line == null) { "Already recording." }
        val microphone = withContext(Dispatchers.IO) {
            try {
                AudioSystem.getTargetDataLine(memoFormat).apply { open(memoFormat) }
            } catch (e: Exception) {
                null
            }
        } ?: error("Couldn't find a microphone on this computer.")
        synchronized(heard) { heard.reset() }
        microphone.start()
        line = microphone
        reading = scope.launch {
            val chunk = ByteArray(Wav.SAMPLE_RATE / 5) // About 0.1 s of audio.
            while (isActive) {
                val count = microphone.read(chunk, 0, chunk.size)
                if (count <= 0 && !microphone.isOpen) break
                synchronized(heard) {
                    val room = maxBytes - heard.size()
                    if (room > 0 && count > 0) heard.write(chunk, 0, minOf(count, room))
                }
            }
        }
    }

    override suspend fun stop(): VoiceMemo {
        val microphone = checkNotNull(line) { "Nothing is being recorded." }
        release(microphone)
        val pcm = synchronized(heard) { heard.toByteArray() }
        return VoiceMemo(Wav.fromPcm16(pcm), Wav.durationMillis(pcm.size))
    }

    override fun cancel() {
        line?.let { scope.launch { release(it) } }
    }

    private suspend fun release(microphone: TargetDataLine) {
        line = null
        reading?.cancel()
        microphone.stop()
        microphone.close() // Wakes the reading loop if it is waiting for samples.
        reading?.join()
        reading = null
    }
}

/** Plays a WAV memo through Java Sound's Clip, which holds the whole memo in memory. */
private class DesktopVoicePlayer : VoicePlayer {
    override suspend fun play(audio: ByteArray) = withContext(Dispatchers.IO) {
        val clip = try {
            AudioSystem.getClip().apply {
                open(AudioSystem.getAudioInputStream(ByteArrayInputStream(audio)))
            }
        } catch (e: Exception) {
            error("Couldn't play this voice memo.")
        }
        try {
            suspendCancellableCoroutine { continuation ->
                clip.addLineListener { event ->
                    if (event.type == LineEvent.Type.STOP && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
                clip.start()
            }
        } finally {
            clip.stop()
            clip.close()
        }
    }
}

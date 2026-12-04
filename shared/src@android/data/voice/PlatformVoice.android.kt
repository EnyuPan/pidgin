package ca.uwaterloo.cs346.pidgin.data.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Process
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoicePlayer
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceRecorder
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * What recording needs from the running app. The activity sets these once at startup:
 * shared code cannot reach a Context or show a permission prompt on its own.
 */
object VoiceHost {
    lateinit var applicationContext: Context

    /** Shows the microphone prompt and reports whether it was granted. */
    var requestPermission: ((onResult: (Boolean) -> Unit) -> Unit)? = null
}

actual fun platformVoiceRecorder(maxMillis: Long): VoiceRecorder = AndroidVoiceRecorder(maxMillis)

actual fun platformVoicePlayer(): VoicePlayer = AndroidVoicePlayer()

/** Reads raw samples from the microphone with AudioRecord and keeps them in memory. */
private class AndroidVoiceRecorder(maxMillis: Long) : VoiceRecorder {
    private val maxBytes = Wav.maxPcmBytes(maxMillis)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val heard = ByteArrayOutputStream()
    private var record: AudioRecord? = null
    private var reading: Job? = null

    @SuppressLint("MissingPermission") // Checked just above creating the AudioRecord.
    override suspend fun start() {
        check(record == null) { "Already recording." }
        if (!hasMicrophonePermission() && !askForPermission()) {
            error("Pidgin needs the microphone to record. You can allow it in Settings.")
        }
        val bufferSize = maxOf(
            AudioRecord.getMinBufferSize(Wav.SAMPLE_RATE, CHANNEL, ENCODING),
            Wav.SAMPLE_RATE // Half a second of audio.
        )
        val microphone = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                Wav.SAMPLE_RATE,
                CHANNEL,
                ENCODING,
                bufferSize
            )
        } catch (e: Exception) {
            null
        }
        if (microphone == null || microphone.state != AudioRecord.STATE_INITIALIZED) {
            microphone?.release()
            error("Couldn't reach the microphone.")
        }
        synchronized(heard) { heard.reset() }
        microphone.startRecording()
        record = microphone
        reading = scope.launch {
            val chunk = ByteArray(bufferSize)
            while (isActive) {
                val count = microphone.read(chunk, 0, chunk.size)
                if (count < 0) break // The microphone was stopped or lost.
                synchronized(heard) {
                    val room = maxBytes - heard.size()
                    if (room > 0) heard.write(chunk, 0, minOf(count, room))
                }
            }
        }
    }

    override suspend fun stop(): VoiceMemo {
        val microphone = checkNotNull(record) { "Nothing is being recorded." }
        release(microphone)
        val pcm = synchronized(heard) { heard.toByteArray() }
        return VoiceMemo(Wav.fromPcm16(pcm), Wav.durationMillis(pcm.size))
    }

    override fun cancel() {
        record?.let { scope.launch { release(it) } }
    }

    private suspend fun release(microphone: AudioRecord) {
        record = null
        reading?.cancel()
        microphone.stop() // Wakes the reading loop if it is waiting for samples.
        reading?.join()
        reading = null
        microphone.release()
    }

    private fun hasMicrophonePermission(): Boolean = VoiceHost.applicationContext.checkPermission(
        Manifest.permission.RECORD_AUDIO,
        Process.myPid(),
        Process.myUid()
    ) == PackageManager.PERMISSION_GRANTED

    private suspend fun askForPermission(): Boolean {
        val request = VoiceHost.requestPermission ?: return false
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                request { granted -> if (continuation.isActive) continuation.resume(granted) }
            }
        }
    }

    private companion object {
        const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
    }
}

/** MediaPlayer plays from a file, so the memo is written to the cache for as long as it plays. */
private class AndroidVoicePlayer : VoicePlayer {
    override suspend fun play(audio: ByteArray) {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("voice-memo", ".wav", VoiceHost.applicationContext.cacheDir)
                .apply { writeBytes(audio) }
        }
        try {
            withContext(Dispatchers.Main) { playFile(file) }
        } finally {
            withContext(Dispatchers.IO) { file.delete() }
        }
    }

    private suspend fun playFile(file: File) = suspendCancellableCoroutine { continuation ->
        val player = MediaPlayer()
        var released = false
        fun release() {
            if (!released) {
                released = true
                player.release()
            }
        }
        continuation.invokeOnCancellation { release() }
        player.setOnCompletionListener {
            release()
            if (continuation.isActive) continuation.resume(Unit)
        }
        player.setOnErrorListener { _, _, _ ->
            release()
            if (continuation.isActive) {
                continuation.resumeWithException(
                    IllegalStateException("Couldn't play this voice memo.")
                )
            }
            true
        }
        try {
            player.setDataSource(file.path)
            player.prepare()
            player.start()
        } catch (e: Exception) {
            release()
            continuation.resumeWithException(
                IllegalStateException("Couldn't play this voice memo.")
            )
        }
    }
}

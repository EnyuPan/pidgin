package ca.uwaterloo.cs346.pidgin.domain.voice

/**
 * A recording made on this device that has not been sent yet: the audio itself (a WAV
 * file, so every platform can play it back) and how long it runs.
 *
 * Not a data class: comparing two recordings byte by byte is never what we want.
 */
class VoiceMemo(val audio: ByteArray, val durationMillis: Long)

/**
 * A voice memo enclosed in a sent letter. The letter only carries where the audio is kept
 * and how long it runs; the audio is fetched when the reader presses play.
 */
data class EnclosedVoiceMemo(val path: String, val durationMillis: Long)

/**
 * The microphone. The domain only says what recording means; how each platform reaches its
 * microphone (and asks permission) is in the data layer (data/voice).
 */
interface VoiceRecorder {
    /** Starts listening. Fails with a readable message if there is no microphone or no permission. */
    suspend fun start()

    /** Stops listening and hands back everything heard since [start]. */
    suspend fun stop(): VoiceMemo

    /** Stops listening and throws the recording away. Safe to call when not recording. */
    fun cancel()
}

/** The speaker. [play] suspends until the audio has finished; cancel the caller to stop early. */
interface VoicePlayer {
    suspend fun play(audio: ByteArray)
}

/** Where enclosed voice memos are kept so the recipient can fetch them. */
interface VoiceMemoRepository {
    /** Stores [memo] as belonging to [ownerId] and returns the path a letter can point to. */
    suspend fun upload(ownerId: String, memo: VoiceMemo): String

    suspend fun download(path: String): ByteArray
}

/** Turns a spoken memo into written words: the AI part of dictation (done with Koog). */
interface Dictation {
    suspend fun transcribe(memo: VoiceMemo): String
}

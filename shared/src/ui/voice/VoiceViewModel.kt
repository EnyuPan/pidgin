package ca.uwaterloo.cs346.pidgin.ui.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceUseCases
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which voice memo is playing, so only its play button shows "stop". */
sealed interface VoiceTrack {
    /** The recording just made on the Write screen. */
    data object Recorded : VoiceTrack

    /** The recording enclosed with the letter being written. */
    data object Enclosed : VoiceTrack

    /** A memo enclosed in a letter that was received. */
    data class Received(val path: String) : VoiceTrack
}

data class VoiceUiState(
    val recording: Boolean = false,
    val recordingMillis: Long = 0,
    /** The latest recording, waiting for the writer to write it out, enclose it or discard it. */
    val recorded: VoiceMemo? = null,
    /** The recording going out with the letter being written. */
    val enclosed: VoiceMemo? = null,
    val dictating: Boolean = false,
    /** Words written out from a recording, waiting to be added to the letter once. */
    val draft: String? = null,
    val playing: VoiceTrack? = null,
    val message: String? = null
) {
    val busy: Boolean
        get() = recording || dictating
}

/**
 * Holds the voice side of writing a letter (recording, dictating, enclosing) and plays
 * memos back, on the Write screen and on received letters.
 */
class VoiceViewModel(private val voice: VoiceUseCases) : ViewModel() {
    private val mutableState = MutableStateFlow(VoiceUiState())
    val state = mutableState.asStateFlow()
    private var recordingClock: Job? = null
    private var playback: Job? = null
    private var playbackCount = 0
    private var starting = false

    fun startRecording() {
        // Starting can wait on the microphone permission prompt; ignore taps meanwhile.
        if (mutableState.value.busy || starting) return
        starting = true
        stopPlaying()
        viewModelScope.launch {
            try {
                voice.startRecording()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update { it.copy(message = e.message ?: "Couldn't start recording.") }
                return@launch
            } finally {
                starting = false
            }
            mutableState.update {
                it.copy(recording = true, recordingMillis = 0, recorded = null, message = null)
            }
            // Counts up on screen, and stops the recording when it reaches the limit.
            recordingClock = viewModelScope.launch {
                val started = TimeSource.Monotonic.markNow()
                while (true) {
                    val elapsed = started.elapsedNow().inWholeMilliseconds
                    mutableState.update { it.copy(recordingMillis = elapsed) }
                    if (elapsed >= VoiceUseCases.MAX_RECORDING_MILLIS) {
                        stopRecording()
                        break
                    }
                    delay(CLOCK_TICK_MILLIS)
                }
            }
        }
    }

    fun stopRecording() {
        if (!mutableState.value.recording) return
        recordingClock?.cancel()
        mutableState.update { it.copy(recording = false) }
        viewModelScope.launch {
            try {
                val memo = voice.stopRecording()
                mutableState.update { it.copy(recorded = memo) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(message = e.message ?: "Couldn't keep that recording.")
                }
            }
        }
    }

    /** Writes the latest recording out as words for the letter (Koog does the listening). */
    fun dictate() {
        val memo = mutableState.value.recorded ?: return
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(dictating = true, message = null) }
            try {
                val draft = voice.dictate(memo)
                mutableState.update { it.copy(draft = draft) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(message = e.message ?: "Couldn't write out your memo. Try again.")
                }
            } finally {
                mutableState.update { it.copy(dictating = false) }
            }
        }
    }

    /** The Write screen has put the draft into the letter. */
    fun draftUsed() {
        mutableState.update { it.copy(draft = null) }
    }

    /** Tucks the latest recording in with the letter, in place of any enclosed before. */
    fun enclose() {
        val memo = mutableState.value.recorded ?: return
        stopPlaying()
        mutableState.update { it.copy(enclosed = memo, recorded = null) }
    }

    fun discardRecording() {
        stopPlaying()
        mutableState.update { it.copy(recorded = null) }
    }

    fun removeEnclosed() {
        stopPlaying()
        mutableState.update { it.copy(enclosed = null) }
    }

    fun playRecorded() {
        mutableState.value.recorded?.let { memo -> play(VoiceTrack.Recorded) { voice.play(memo) } }
    }

    fun playEnclosed() {
        mutableState.value.enclosed?.let { memo -> play(VoiceTrack.Enclosed) { voice.play(memo) } }
    }

    fun playReceived(memo: EnclosedVoiceMemo) {
        play(VoiceTrack.Received(memo.path)) { voice.playEnclosed(memo) }
    }

    fun stopPlaying() {
        playback?.cancel()
        playback = null
        mutableState.update { it.copy(playing = null) }
    }

    fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }

    /** Forgets everything about the letter that was being written (sent, or closed). */
    fun reset() {
        stopPlaying()
        recordingClock?.cancel()
        voice.cancelRecording()
        mutableState.value = VoiceUiState()
    }

    private fun play(track: VoiceTrack, playIt: suspend () -> Unit) {
        if (mutableState.value.recording) return
        playback?.cancel()
        val thisPlayback = ++playbackCount
        mutableState.update { it.copy(playing = track, message = null) }
        playback = viewModelScope.launch {
            try {
                playIt()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update {
                    it.copy(
                        message =
                        e.message ?: "Couldn't play this voice memo."
                    )
                }
            } finally {
                // Another memo (or this one again) may have started since; leave that one be.
                if (thisPlayback == playbackCount) mutableState.update { it.copy(playing = null) }
            }
        }
    }

    override fun onCleared() {
        voice.cancelRecording()
    }

    private companion object {
        const val CLOCK_TICK_MILLIS = 200L
    }
}

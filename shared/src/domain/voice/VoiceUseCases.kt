package ca.uwaterloo.cs346.pidgin.domain.voice

/**
 * What a writer can do with their voice: record a memo, have it written out as a letter
 * draft, listen back, and listen to a memo enclosed in a letter they received.
 *
 * Enclosing a memo in a letter happens when the letter is sent (LetterUseCases.send), since
 * the memo is uploaded together with the letter.
 */
class VoiceUseCases(
    private val recorder: VoiceRecorder,
    private val player: VoicePlayer,
    private val memos: VoiceMemoRepository,
    private val dictation: Dictation
) {
    suspend fun startRecording() = recorder.start()

    suspend fun stopRecording(): VoiceMemo {
        val memo = recorder.stop()
        require(memo.durationMillis >= MIN_RECORDING_MILLIS) {
            "That was too short to keep. Try again and say a little more."
        }
        return memo
    }

    fun cancelRecording() = recorder.cancel()

    /** The memo written out as the start of a letter, for the writer to refine. */
    suspend fun dictate(memo: VoiceMemo): String {
        val draft = dictation.transcribe(memo).trim()
        check(draft.isNotEmpty()) { "Pidgin couldn't make out any words. Try recording again." }
        return draft
    }

    suspend fun play(memo: VoiceMemo) = player.play(memo.audio)

    suspend fun playEnclosed(memo: EnclosedVoiceMemo) = player.play(memos.download(memo.path))

    companion object {
        /** Two minutes: long enough for a spoken letter, short enough to send quickly. */
        const val MAX_RECORDING_MILLIS = 120_000L
        const val MIN_RECORDING_MILLIS = 1_000L
    }
}

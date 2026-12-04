package ca.uwaterloo.cs346.pidgin.domain.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class VoiceUseCasesTest {
    private var nextRecording = VoiceMemo(byteArrayOf(1, 2), durationMillis = 5_000)
    private var transcript = "  Dear Sam, the lake froze last night.  "
    private val played = mutableListOf<ByteArray>()
    private val downloads = mutableListOf<String>()

    private val useCases = VoiceUseCases(
        recorder = object : VoiceRecorder {
            override suspend fun start() = Unit
            override suspend fun stop() = nextRecording
            override fun cancel() = Unit
        },
        player = object : VoicePlayer {
            override suspend fun play(audio: ByteArray) {
                played.add(audio)
            }
        },
        memos = object : VoiceMemoRepository {
            override suspend fun upload(ownerId: String, memo: VoiceMemo) = "unused"
            override suspend fun download(path: String): ByteArray {
                downloads.add(path)
                return byteArrayOf(9)
            }
        },
        dictation = object : Dictation {
            override suspend fun transcribe(memo: VoiceMemo) = transcript
        }
    )

    @Test
    fun `stopping hands back the recording`() = runTest {
        useCases.startRecording()

        assertEquals(5_000, useCases.stopRecording().durationMillis)
    }

    @Test
    fun `a recording under a second is not kept`() = runTest {
        nextRecording = VoiceMemo(byteArrayOf(1), durationMillis = 400)
        useCases.startRecording()

        assertFailsWith<IllegalArgumentException> { useCases.stopRecording() }
    }

    @Test
    fun `dictation trims the written-out words`() = runTest {
        assertEquals("Dear Sam, the lake froze last night.", useCases.dictate(nextRecording))
    }

    @Test
    fun `dictation that hears no words says so`() = runTest {
        transcript = "   "

        val error = assertFailsWith<IllegalStateException> { useCases.dictate(nextRecording) }
        assertEquals("Pidgin couldn't make out any words. Try recording again.", error.message)
    }

    @Test
    fun `an enclosed memo is downloaded from its path and played`() = runTest {
        useCases.playEnclosed(EnclosedVoiceMemo("sender/a.wav", 3_000))

        assertEquals(listOf("sender/a.wav"), downloads)
        assertContentEquals(byteArrayOf(9), played.single())
    }
}

package ca.uwaterloo.cs346.pidgin.data.voice

import ai.koog.http.client.ktor.KtorKoogHttpClient
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.openrouter.OpenRouterLLMClient
import ai.koog.prompt.executor.clients.openrouter.OpenRouterModels
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.message.AttachmentContent
import ai.koog.prompt.message.AttachmentSource
import ca.uwaterloo.cs346.pidgin.domain.voice.Dictation
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.resources.Res
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Dictation with Koog, the course's LLM library. The recording is sent, as audio, to
 * Gemini 2.5 Flash through OpenRouter, which listens and writes out what was said as the
 * start of a letter.
 *
 * Koog's ready-made Gemini model does not list audio among its abilities, so this copy adds
 * it; without that, Koog refuses to attach audio to the prompt.
 *
 * The OpenRouter key is read from `shared/composeResources/files/openrouter.key`, a file
 * that is never committed (see docs/voice-memos.md). Without it, dictation says it is not
 * set up, and recording and enclosing memos still work.
 */
class KoogDictation : Dictation {
    private val model = OpenRouterModels.Gemini2_5Flash.let {
        it.copy(capabilities = it.capabilities.orEmpty() + LLMCapability.Audio)
    }
    private var client: OpenRouterLLMClient? = null
    private val clientLock = Mutex()

    override suspend fun transcribe(memo: VoiceMemo): String {
        val dictationPrompt = prompt("pidgin-dictation") {
            system(INSTRUCTIONS)
            user {
                text("Here is my voice memo. Write it out as my letter.")
                audio(
                    AttachmentSource.Audio(
                        content = AttachmentContent.Binary.Bytes(memo.audio),
                        format = "wav"
                    )
                )
            }
        }
        val llm = client()
        val reply = try {
            llm.execute(dictationPrompt, model)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Koog's errors can quote the request; never show those (or the key) to the writer.
            throw IllegalStateException(
                "Pidgin couldn't write out your memo just now. Check your connection and try again."
            )
        }
        return reply.textContent()
    }

    private suspend fun client(): OpenRouterLLMClient = clientLock.withLock {
        client ?: OpenRouterLLMClient(
            apiKey = checkNotNull(apiKey()) { "Dictation isn't set up on this copy of Pidgin." },
            httpClientFactory = KtorKoogHttpClient.Factory()
        ).also { client = it }
    }

    private suspend fun apiKey(): String? = try {
        Res.readBytes(KEY_FILE).decodeToString().trim().takeIf { it.isNotEmpty() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null // No key file in this build.
    }

    private companion object {
        const val KEY_FILE = "files/openrouter.key"

        val INSTRUCTIONS = """
            You help someone write a personal letter by speaking it. You will hear a voice memo.
            Write down what they said as the body of their letter, in their own words and voice.
            Remove filler words (um, uh, like), false starts and repeated words. Add punctuation
            and break it into paragraphs where they change subject.
            Do not add anything they did not say: no greeting, sign-off, summary or commentary.
            Write in the language they spoke. Reply with the letter text only.
        """.trimIndent()
    }
}

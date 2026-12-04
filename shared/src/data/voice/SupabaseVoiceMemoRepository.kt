package ca.uwaterloo.cs346.pidgin.data.voice

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemo
import ca.uwaterloo.cs346.pidgin.domain.voice.VoiceMemoRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps voice memos in the private `voice-memos` bucket of Supabase Storage. Each memo is
 * filed under its sender's id; who may read it back is decided by the bucket's policies
 * (docs/sql-add-voice-memos.sql): the sender, and the recipient once the letter has landed.
 */
class SupabaseVoiceMemoRepository(
    private val client: HttpClient,
    private val session: SupabaseSession
) : VoiceMemoRepository {
    private val objectsUrl = "${SupabaseConfig.PROJECT_URL}/storage/v1/object"

    // A memo never changes once sent, so one played twice is only downloaded once.
    private val downloaded = mutableMapOf<String, ByteArray>()
    private val downloadedLock = Mutex()

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun upload(ownerId: String, memo: VoiceMemo): String {
        val path = "$ownerId/${Uuid.random()}.wav"
        val response = client.post("$objectsUrl/$BUCKET/$path") {
            signedIn()
            contentType(WAV)
            setBody(memo.audio)
        }
        requireSuccess(
            response,
            "Could not send the voice memo. Check your connection and try again."
        )
        downloadedLock.withLock { downloaded[path] = memo.audio }
        return path
    }

    override suspend fun download(path: String): ByteArray {
        downloadedLock.withLock { downloaded[path] }?.let { return it }
        val response = client.get("$objectsUrl/authenticated/$BUCKET/$path") { signedIn() }
        requireSuccess(
            response,
            "Could not fetch the voice memo. Check your connection and try again."
        )
        val audio = response.readRawBytes()
        downloadedLock.withLock { downloaded[path] = audio }
        return audio
    }

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
    }

    private fun requireSuccess(response: HttpResponse, otherwise: String) {
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401 -> "Your session has expired. Sign in again."
                // Storage answers 400/403/404 when a policy refuses or the memo is missing.
                400, 403, 404 -> "This voice memo isn't available."
                413 -> "That voice memo is too large to send."
                else -> otherwise
            }
        }
    }

    private companion object {
        const val BUCKET = "voice-memos"
        val WAV = ContentType("audio", "wav")
    }
}

package ca.uwaterloo.cs346.pidgin.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.time.Instant

/**
 * Reads and writes the Supabase `letters` table through Supabase's REST API (PostgREST)
 * with Ktor.
 *
 * Supabase stores every letter from the moment it is sealed, but recipients only ask
 * for letters whose arrival time has passed. Row Level Security should enforce the same
 * rule once accounts exist (see ARCHITECTURE.md section 3).
 */
class LetterRemoteDataSource(private val client: HttpClient, private val config: SupabaseConfig) {
    val isEnabled: Boolean get() = config.isConfigured

    suspend fun upload(letter: LetterDto) {
        client.post("${config.url}/rest/v1/letters") {
            authorize()
            contentType(ContentType.Application.Json)
            // Retrying an upload that already succeeded is harmless.
            header("Prefer", "resolution=ignore-duplicates,return=minimal")
            setBody(listOf(letter))
        }
    }

    suspend fun fetchLanded(recipientHandle: String, now: Instant): List<LetterDto> =
        client.get("${config.url}/rest/v1/letters") {
            authorize()
            parameter("select", "*")
            parameter("recipient_handle", "eq.$recipientHandle")
            parameter("arrives_at", "lte.$now")
        }.body()

    private fun HttpRequestBuilder.authorize() {
        header("apikey", config.anonKey)
        header(HttpHeaders.Authorization, "Bearer ${config.anonKey}")
    }
}

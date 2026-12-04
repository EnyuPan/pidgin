package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyRepository
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseSkyRepository(private val client: HttpClient, private val session: SupabaseSession) :
    SkyRepository {
    private val skyUrl = "${SupabaseConfig.PROJECT_URL}/rest/v1/sky_letters"

    override suspend fun post(letter: SkyLetter): SkyLetter {
        val response = client.post(skyUrl) {
            signedIn()
            parameter("select", SKY_SELECT)
            header("Prefer", "return=representation")
            setBody(letter.toJson())
        }
        return rows(response).single()
    }

    override suspend fun recent(limit: Int): List<SkyLetter> {
        val response = client.get(skyUrl) {
            signedIn()
            parameter("select", SKY_SELECT)
            parameter("order", "posted_at.desc")
            parameter("limit", limit.toString())
        }
        return rows(response)
    }

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
        contentType(ContentType.Application.Json)
    }

    private suspend fun rows(response: HttpResponse): List<SkyLetter> {
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not reach the sky. Check your connection and try again."
            }
        }
        return Json.parseToJsonElement(body).jsonArray.map { it.jsonObject.toSkyLetter() }
    }

    private fun SkyLetter.toJson() = buildJsonObject {
        put("author_id", authorId)
        put("body", body)
        put("posted_at", postedAt.toString())
        put("place_id", place.id)
        put("place_name", place.name)
        put("place_country", place.country)
        put("place_latitude", place.latitude)
        put("place_longitude", place.longitude)
        put("paper", stationery.paper.id)
        put("font", stationery.font.id)
        // Only sent with a memo, so plain skywritings work before the voice memo SQL has run.
        voiceMemo?.let {
            put("voice_memo_path", it.path)
            put("voice_memo_millis", it.durationMillis)
        }
    }.toString()

    private fun JsonObject.toSkyLetter(): SkyLetter {
        val author = checkNotNull(this["author"]?.jsonObject)
        return SkyLetter(
            id = checkNotNull(string("id")),
            authorId = checkNotNull(string("author_id")),
            authorName = checkNotNull(author.string("display_name")),
            authorHandle = checkNotNull(author.string("handle")),
            body = checkNotNull(string("body")),
            postedAt = Instant.parse(checkNotNull(string("posted_at"))),
            place = Place(
                id = checkNotNull(string("place_id")),
                name = checkNotNull(string("place_name")),
                country = checkNotNull(string("place_country")),
                latitude = checkNotNull(number("place_latitude")),
                longitude = checkNotNull(number("place_longitude"))
            ),
            stationery = Stationery(
                paper = LetterPaper.fromId(string("paper")),
                font = LetterFont.fromId(string("font"))
            ),
            voiceMemo = string("voice_memo_path")?.let { path ->
                EnclosedVoiceMemo(path, string("voice_memo_millis")?.toLongOrNull() ?: 0L)
            }
        )
    }

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.number(key: String) = string(key)?.toDoubleOrNull()

    private companion object {
        const val SKY_SELECT =
            "*,author:profiles!sky_letters_author_id_fkey(handle,display_name)"
    }
}

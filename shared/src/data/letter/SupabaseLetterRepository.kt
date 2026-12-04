package ca.uwaterloo.cs346.pidgin.data.letter

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterRepository
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.SkywritingQuote
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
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

class SupabaseLetterRepository(
    private val client: HttpClient,
    private val session: SupabaseSession
) : LetterRepository {
    private val lettersUrl = "${SupabaseConfig.PROJECT_URL}/rest/v1/letters"

    override suspend fun send(letter: Letter): Letter {
        val response = client.post(lettersUrl) {
            signedIn()
            parameter("select", LETTER_SELECT)
            header("Prefer", "return=representation")
            setBody(letter.toJson())
        }
        return rows(response).single()
    }

    override suspend fun sentBy(profileId: String): List<Letter> = client.get(lettersUrl) {
        signedIn()
        parameter("select", LETTER_SELECT)
        parameter("sender_id", "eq.$profileId")
        parameter("order", "sent_at.desc")
    }.let { rows(it) }

    override suspend fun receivedBy(profileId: String, now: Instant): List<Letter> =
        client.get(lettersUrl) {
            signedIn()
            parameter("select", LETTER_SELECT)
            parameter("recipient_id", "eq.$profileId")
            parameter("arrives_at", "lte.$now")
            parameter("order", "arrives_at.desc")
        }.let { rows(it) }

    override suspend fun markRead(letterId: String, profileId: String, readAt: Instant) {
        val response = client.patch(lettersUrl) {
            signedIn()
            parameter("id", "eq.$letterId")
            parameter("recipient_id", "eq.$profileId")
            parameter("read_at", "is.null")
            header("Prefer", "return=minimal")
            setBody(buildJsonObject { put("read_at", readAt.toString()) }.toString())
        }
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not mark this letter as read. Check your connection and try again."
            }
        }
    }

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
        contentType(ContentType.Application.Json)
    }

    private suspend fun rows(response: HttpResponse): List<Letter> {
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not reach your letters. Check your connection and try again."
            }
        }
        return Json.parseToJsonElement(body).jsonArray.map { it.jsonObject.toLetter() }
    }

    private fun Letter.toJson() = buildJsonObject {
        put("sender_id", senderId)
        put("recipient_id", recipientId)
        put("body", body)
        put("paper", stationery.paper.id)
        put("font", stationery.font.id)
        put("written_at", writtenAt.toString())
        put("sent_at", sentAt.toString())
        put("arrives_at", arrivesAt.toString())
        put("origin_id", origin.id)
        put("origin_name", origin.name)
        put("origin_country", origin.country)
        put("origin_latitude", origin.latitude)
        put("origin_longitude", origin.longitude)
        put("destination_id", destination.id)
        put("destination_name", destination.name)
        put("destination_country", destination.country)
        put("destination_latitude", destination.latitude)
        put("destination_longitude", destination.longitude)
        put("distance_km", distanceKm)
        // Only sent when there is a memo, so letters without one still work on a database
        // that has not run docs/sql-add-voice-memos.sql yet.
        voiceMemo?.let {
            put("voice_memo_path", it.path)
            put("voice_memo_millis", it.durationMillis)
        }
        // Only the link is stored. The quote is read back from the skywriting itself, so a
        // sender can't put words in the recipient's mouth.
        inReplyTo?.let { put("reply_to_sky_letter_id", it.skyLetterId) }
    }.toString()

    private fun JsonObject.toLetter(): Letter {
        val sender = checkNotNull(this["sender"]?.jsonObject)
        val recipient = checkNotNull(this["recipient"]?.jsonObject)
        return Letter(
            id = checkNotNull(string("id")),
            senderId = checkNotNull(string("sender_id")),
            senderName = checkNotNull(sender.string("display_name")),
            senderHandle = checkNotNull(sender.string("handle")),
            recipientId = checkNotNull(string("recipient_id")),
            recipientName = checkNotNull(recipient.string("display_name")),
            recipientHandle = checkNotNull(recipient.string("handle")),
            body = checkNotNull(string("body")),
            writtenAt = Instant.parse(checkNotNull(string("written_at"))),
            sentAt = Instant.parse(checkNotNull(string("sent_at"))),
            arrivesAt = Instant.parse(checkNotNull(string("arrives_at"))),
            readAt = string("read_at")?.let { Instant.parse(it) },
            origin = Place(
                id = checkNotNull(string("origin_id")),
                name = checkNotNull(string("origin_name")),
                country = checkNotNull(string("origin_country")),
                latitude = checkNotNull(number("origin_latitude")),
                longitude = checkNotNull(number("origin_longitude"))
            ),
            destination = Place(
                id = checkNotNull(string("destination_id")),
                name = checkNotNull(string("destination_name")),
                country = checkNotNull(string("destination_country")),
                latitude = checkNotNull(number("destination_latitude")),
                longitude = checkNotNull(number("destination_longitude"))
            ),
            distanceKm = checkNotNull(number("distance_km")),
            stationery = Stationery(
                paper = LetterPaper.fromId(string("paper")),
                font = LetterFont.fromId(string("font"))
            ),
            voiceMemo = string("voice_memo_path")?.let { path ->
                EnclosedVoiceMemo(path, string("voice_memo_millis")?.toLongOrNull() ?: 0L)
            },
            inReplyTo = (this["reply_to"] as? JsonObject)?.let { sky ->
                SkywritingQuote(
                    skyLetterId = checkNotNull(sky.string("id")),
                    body = checkNotNull(sky.string("body")),
                    placeName = checkNotNull(sky.string("place_name"))
                )
            }
        )
    }

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.number(key: String) = string(key)?.toDoubleOrNull()

    private companion object {
        const val LETTER_SELECT =
            "*,sender:profiles!letters_sender_id_fkey(handle,display_name)," +
                "recipient:profiles!letters_recipient_id_fkey(handle,display_name)," +
                // The skywriting a letter answers (docs/sql-add-skywriting-replies.sql).
                "reply_to:sky_letters!letters_reply_to_sky_letter_id_fkey(id,body,place_name)"
    }
}

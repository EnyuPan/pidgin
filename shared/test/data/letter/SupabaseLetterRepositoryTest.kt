package ca.uwaterloo.cs346.pidgin.data.letter

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.Letter
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Place
import ca.uwaterloo.cs346.pidgin.domain.letter.SkywritingQuote
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.voice.EnclosedVoiceMemo
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SupabaseLetterRepositoryTest {
    private val session = object : SupabaseSession {
        override val accessToken: String? = "test-token"
    }

    private val row = """
        [{
          "id":"letter-1",
          "sender_id":"sender-id",
          "recipient_id":"recipient-id",
          "body":"A letter",
          "written_at":"2026-10-22T12:00:00Z",
          "sent_at":"2026-10-22T12:00:00Z",
          "arrives_at":"2026-10-22T13:00:00Z",
          "origin_id":"waterloo",
          "origin_name":"Waterloo",
          "origin_country":"Canada",
          "origin_latitude":43.4643,
          "origin_longitude":-80.5204,
          "destination_id":"toronto",
          "destination_name":"Toronto",
          "destination_country":"Canada",
          "destination_latitude":43.6532,
          "destination_longitude":-79.3832,
          "distance_km":94.2,
          "sender":{"handle":"sender","display_name":"Sender"},
          "recipient":{"handle":"recipient","display_name":"Recipient"}
        }]
    """.trimIndent()

    @Test
    fun `received letters query includes recipient and arrival cutoff`() = runTest {
        val now = Instant.parse("2026-10-22T14:00:00Z")
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/rest/v1/letters", request.url.encodedPath)
                assertEquals("eq.recipient-id", request.url.parameters["recipient_id"])
                assertEquals("lte.$now", request.url.parameters["arrives_at"])
                assertEquals("Bearer test-token", request.headers["Authorization"])
                respond(row)
            }
        )

        client.use {
            val letters = SupabaseLetterRepository(client, session).receivedBy("recipient-id", now)
            assertEquals(1, letters.size)
            assertEquals("Sender", letters.single().senderName)
            assertEquals("A letter", letters.single().body)
            assertEquals("Toronto", letters.single().destination.name)
            assertEquals(null, letters.single().readAt)
            assertTrue(letters.single().isUnread)
        }
    }

    @Test
    fun `received letters map read timestamp`() = runTest {
        val readAt = "2026-10-22T14:00:00Z"
        val readRow = row.replace(
            "\"distance_km\":94.2,",
            "\"distance_km\":94.2,\n\"read_at\":\"$readAt\","
        )
        val client = HttpClient(MockEngine { respond(readRow) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertEquals(Instant.parse(readAt), letter.readAt)
            assertFalse(letter.isUnread)
        }
    }

    @Test
    fun `mark read updates only the selected unread letter for its recipient`() = runTest {
        val readAt = Instant.parse("2026-10-22T14:00:00Z")
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Patch, request.method)
                assertEquals("/rest/v1/letters", request.url.encodedPath)
                assertEquals("eq.letter-1", request.url.parameters["id"])
                assertEquals("eq.recipient-id", request.url.parameters["recipient_id"])
                assertEquals("is.null", request.url.parameters["read_at"])
                assertEquals("return=minimal", request.headers["Prefer"])
                val body = assertIs<TextContent>(request.body)
                assertTrue(body.text.contains("\"read_at\":\"$readAt\""))
                respond("", HttpStatusCode.NoContent)
            }
        )

        client.use {
            SupabaseLetterRepository(client, session).markRead("letter-1", "recipient-id", readAt)
        }
    }

    @Test
    fun `send stores letter and maps returned row`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/rest/v1/letters", request.url.encodedPath)
                assertEquals("return=representation", request.headers["Prefer"])
                respond(row)
            }
        )

        client.use {
            val result = SupabaseLetterRepository(client, session).send(
                Letter(
                    id = "",
                    senderId = "sender-id",
                    senderName = "Sender",
                    senderHandle = "sender",
                    recipientId = "recipient-id",
                    recipientName = "Recipient",
                    recipientHandle = "recipient",
                    body = "A letter",
                    writtenAt = Instant.parse("2026-10-22T12:00:00Z"),
                    sentAt = Instant.parse("2026-10-22T12:00:00Z"),
                    arrivesAt = Instant.parse("2026-10-22T13:00:00Z"),
                    origin = Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
                    destination = Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
                    distanceKm = 94.2
                )
            )
            assertEquals("letter-1", result.id)
        }
    }

    @Test
    fun `send writes the paper and font ids`() = runTest {
        var sentBody = ""
        val client = HttpClient(
            MockEngine { request ->
                sentBody = assertIs<TextContent>(request.body).text
                respond(row)
            }
        )

        client.use {
            SupabaseLetterRepository(client, session).send(
                Letter(
                    id = "",
                    senderId = "sender-id",
                    senderName = "Sender",
                    senderHandle = "sender",
                    recipientId = "recipient-id",
                    recipientName = "Recipient",
                    recipientHandle = "recipient",
                    body = "A letter",
                    writtenAt = Instant.parse("2026-10-22T12:00:00Z"),
                    sentAt = Instant.parse("2026-10-22T12:00:00Z"),
                    arrivesAt = Instant.parse("2026-10-22T13:00:00Z"),
                    origin = Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
                    destination = Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
                    distanceKm = 94.2,
                    stationery = Stationery(LetterPaper.Birthday, LetterFont.Handwritten)
                )
            )
        }

        assertTrue(sentBody.contains("\"paper\":\"birthday\""))
        assertTrue(sentBody.contains("\"font\":\"handwritten\""))
        // No memo, no memo columns: works before docs/sql-add-voice-memos.sql has run.
        assertFalse(sentBody.contains("voice_memo"))
    }

    @Test
    fun `send writes only the id of the skywriting it answers`() = runTest {
        var sentBody = ""
        val client = HttpClient(
            MockEngine { request ->
                sentBody = assertIs<TextContent>(request.body).text
                respond(row)
            }
        )

        client.use {
            SupabaseLetterRepository(client, session).send(
                Letter(
                    id = "",
                    senderId = "sender-id",
                    senderName = "Sender",
                    senderHandle = "sender",
                    recipientId = "recipient-id",
                    recipientName = "Recipient",
                    recipientHandle = "recipient",
                    body = "A letter",
                    writtenAt = Instant.parse("2026-10-22T12:00:00Z"),
                    sentAt = Instant.parse("2026-10-22T12:00:00Z"),
                    arrivesAt = Instant.parse("2026-10-22T13:00:00Z"),
                    origin = Place("waterloo", "Waterloo", "Canada", 43.4643, -80.5204),
                    destination = Place("toronto", "Toronto", "Canada", 43.6532, -79.3832),
                    distanceKm = 94.2,
                    inReplyTo = SkywritingQuote("sky-1", "Snow today", "Toronto")
                )
            )
        }

        assertTrue(sentBody.contains("\"reply_to_sky_letter_id\":\"sky-1\""))
        // The quote comes back from the skywriting itself, never from the sender.
        assertFalse(sentBody.contains("Snow today"))
    }

    @Test
    fun `a row answering a skywriting maps to its quote`() = runTest {
        val replyRow = row.replace(
            "\"distance_km\":94.2,",
            "\"distance_km\":94.2,\"reply_to\":" +
                "{\"id\":\"sky-1\",\"body\":\"Snow today\",\"place_name\":\"Toronto\"},"
        )
        val client = HttpClient(MockEngine { respond(replyRow) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertEquals(SkywritingQuote("sky-1", "Snow today", "Toronto"), letter.inReplyTo)
        }
    }

    @Test
    fun `a row whose skywriting is gone or absent quotes nothing`() = runTest {
        val goneRow = row.replace(
            "\"distance_km\":94.2,",
            "\"distance_km\":94.2,\"reply_to\":null,"
        )
        val client = HttpClient(MockEngine { respond(goneRow) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertNull(letter.inReplyTo)
        }
    }

    @Test
    fun `a row with a voice memo maps to an enclosed memo`() = runTest {
        val memoRow = row.replace(
            "\"distance_km\":94.2,",
            "\"distance_km\":94.2,\"voice_memo_path\":\"sender-id/a.wav\",\"voice_memo_millis\":4200,"
        )
        val client = HttpClient(MockEngine { respond(memoRow) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertEquals(EnclosedVoiceMemo("sender-id/a.wav", 4_200), letter.voiceMemo)
        }
    }

    @Test
    fun `a row without a voice memo has none`() = runTest {
        val client = HttpClient(MockEngine { respond(row) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertNull(letter.voiceMemo)
        }
    }

    @Test
    fun `a row with paper and font maps to that stationery`() = runTest {
        val styledRow = row.replace(
            "\"distance_km\":94.2,",
            "\"distance_km\":94.2,\n\"paper\":\"airmail\",\n\"font\":\"typewriter\","
        )
        val client = HttpClient(MockEngine { respond(styledRow) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertEquals(Stationery(LetterPaper.Airmail, LetterFont.Typewriter), letter.stationery)
        }
    }

    @Test
    fun `a row without paper and font maps to the default stationery`() = runTest {
        val client = HttpClient(MockEngine { respond(row) })

        client.use {
            val letter = SupabaseLetterRepository(client, session)
                .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
                .single()

            assertEquals(Stationery.Default, letter.stationery)
        }
    }

    @Test
    fun `signed out letters requests fail before making a request`() = runTest {
        val signedOut = object : SupabaseSession {
            override val accessToken: String? = null
        }
        val client = HttpClient(MockEngine { error("Request must not be sent") })

        client.use {
            assertFailsWith<IllegalStateException> {
                SupabaseLetterRepository(client, signedOut)
                    .receivedBy("recipient-id", Instant.parse("2026-10-22T14:00:00Z"))
            }
        }
    }

    @Test
    fun `server errors are surfaced without raw response details`() = runTest {
        val client = HttpClient(
            MockEngine {
                respond("sensitive server details", HttpStatusCode.InternalServerError)
            }
        )

        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseLetterRepository(client, session)
                    .sentBy("sender-id")
            }
            assertEquals(
                "Could not reach your letters. Check your connection and try again.",
                error.message
            )
        }
    }
}

package ca.uwaterloo.cs346.pidgin.data.remote

import ca.uwaterloo.cs346.pidgin.fakes.TestData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class LetterRemoteDataSourceTest {
    private val config = SupabaseConfig(url = "https://example.supabase.co", anonKey = "anon-key")
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun fetchesOnlyLandedLettersForTheRecipient() = runTest {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/rest/v1/letters", request.url.encodedPath)
            assertEquals("eq.lacia", request.url.parameters["recipient_handle"])
            assertEquals("lte.2026-09-11T13:00:00Z", request.url.parameters["arrives_at"])
            assertEquals("anon-key", request.headers["apikey"])
            assertEquals("Bearer anon-key", request.headers[HttpHeaders.Authorization])
            respond(SAMPLE_RESPONSE, HttpStatusCode.OK, jsonHeaders)
        }
        val remote = LetterRemoteDataSource(HttpClientFactory.create(engine), config)

        val letters = remote.fetchLanded("lacia", TestData.now)

        val letter = letters.single()
        assertEquals("Daniel", letter.senderName)
        val entity = letter.toReceivedEntity()
        assertEquals("RECEIVED", entity.direction)
        assertEquals(
            Instant.parse("2026-09-11T09:00:00Z").toEpochMilliseconds(),
            entity.arrivesAtMillis
        )
    }

    @Test
    fun uploadsLettersAsAJSONArray() = runTest {
        var body = ""
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Post, request.method)
            body = request.body.toByteArray().decodeToString()
            respond("", HttpStatusCode.Created)
        }
        val remote = LetterRemoteDataSource(HttpClientFactory.create(engine), config)
        val letter = TestData.letter(handle = "minji")

        remote.upload(letter.toDto(TestData.profile))

        assertTrue(body.startsWith("[{"), body)
        assertTrue(body.contains("\"recipient_handle\":\"minji\""), body)
        assertTrue(body.contains("\"sender_handle\":\"lacia\""), body)
    }

    @Test
    fun serverErrorsAreThrownRatherThanReturnedAsData() = runTest {
        val engine = MockEngine { respond("oops", HttpStatusCode.InternalServerError) }
        val remote = LetterRemoteDataSource(HttpClientFactory.create(engine), config)

        assertFailsWith<ServerResponseException> { remote.fetchLanded("lacia", TestData.now) }
    }

    @Test
    fun isDisabledWithoutCredentials() {
        val remote =
            LetterRemoteDataSource(
                HttpClientFactory.create(
                    MockEngine {
                        error("unused")
                    }
                ),
                SupabaseConfig("", "")
            )

        assertEquals(false, remote.isEnabled)
    }

    private companion object {
        val SAMPLE_RESPONSE = """
            [{
              "id": "abc",
              "sender_handle": "daniel",
              "sender_name": "Daniel",
              "recipient_handle": "lacia",
              "recipient_name": "Lacia",
              "origin_id": "lisbon", "origin_name": "Lisbon", "origin_country": "Portugal",
              "origin_latitude": 38.72, "origin_longitude": -9.14,
              "destination_id": "waterloo", "destination_name": "Waterloo", "destination_country": "Canada",
              "destination_latitude": 43.46, "destination_longitude": -80.52,
              "body": "Dear Lacia,",
              "written_at": "2026-09-05T10:00:00+00:00",
              "sent_at": "2026-09-05T10:00:00+00:00",
              "arrives_at": "2026-09-11T09:00:00+00:00",
              "distance_km": 5700.0,
              "created_at": "2026-09-05T10:00:01+00:00"
            }]
        """.trimIndent()
    }
}

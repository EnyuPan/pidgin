package ca.uwaterloo.cs346.pidgin.data.sky

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterFont
import ca.uwaterloo.cs346.pidgin.domain.letter.LetterPaper
import ca.uwaterloo.cs346.pidgin.domain.letter.Stationery
import ca.uwaterloo.cs346.pidgin.domain.letter.letterPlaces
import ca.uwaterloo.cs346.pidgin.domain.sky.SkyLetter
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SupabaseSkyRepositoryTest {
    private val session = object : SupabaseSession {
        override val accessToken: String? = "test-token"
    }
    private val waterloo = letterPlaces.first { it.id == "waterloo" }
    private val skyLetterJson =
        """
        [{
          "id": "sky-1",
          "author_id": "author-id",
          "body": "Missing the sea.",
          "posted_at": "2026-11-11T12:00:00Z",
          "place_id": "waterloo",
          "place_name": "Waterloo",
          "place_country": "Canada",
          "place_latitude": 43.4643,
          "place_longitude": -80.5204,
          "author": {"handle": "author", "display_name": "Author"}
        }]
        """.trimIndent()

    @Test
    fun `post sends the skywriting signed in and reads back the saved row`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/rest/v1/sky_letters", request.url.encodedPath)
                assertEquals("Bearer test-token", request.headers["Authorization"])
                val sent = (request.body as TextContent).text
                assertTrue("\"author_id\":\"author-id\"" in sent)
                assertTrue("\"place_id\":\"waterloo\"" in sent)
                respond(skyLetterJson)
            }
        )
        client.use {
            val saved = SupabaseSkyRepository(client, session).post(
                SkyLetter(
                    id = "",
                    authorId = "author-id",
                    authorName = "Author",
                    authorHandle = "author",
                    body = "Missing the sea.",
                    place = waterloo,
                    postedAt = Instant.parse("2026-11-11T12:00:00Z")
                )
            )
            assertEquals("sky-1", saved.id)
            assertEquals("Author", saved.authorName)
            assertEquals(waterloo, saved.place)
        }
    }

    @Test
    fun `post writes the paper and font ids`() = runTest {
        var sent = ""
        val client = HttpClient(
            MockEngine { request ->
                sent = (request.body as TextContent).text
                respond(skyLetterJson)
            }
        )
        client.use {
            SupabaseSkyRepository(client, session).post(
                SkyLetter(
                    id = "",
                    authorId = "author-id",
                    authorName = "Author",
                    authorHandle = "author",
                    body = "Missing the sea.",
                    place = waterloo,
                    postedAt = Instant.parse("2026-11-11T12:00:00Z"),
                    stationery = Stationery(LetterPaper.Birthday, LetterFont.Handwritten)
                )
            )
        }
        assertTrue(sent.contains("\"paper\":\"birthday\""))
        assertTrue(sent.contains("\"font\":\"handwritten\""))
    }

    @Test
    fun `a row with paper and font maps to that stationery`() = runTest {
        val json = skyLetterJson.replace(
            "\"place_id\"",
            "\"paper\": \"airmail\", \"font\": \"typewriter\", \"place_id\""
        )
        val client = HttpClient(MockEngine { respond(json) })
        client.use {
            val letter = SupabaseSkyRepository(client, session).recent(1).single()
            assertEquals(Stationery(LetterPaper.Airmail, LetterFont.Typewriter), letter.stationery)
        }
    }

    @Test
    fun `a row without paper and font maps to the default stationery`() = runTest {
        val client = HttpClient(MockEngine { respond(skyLetterJson) })
        client.use {
            val letter = SupabaseSkyRepository(client, session).recent(1).single()
            assertEquals(Stationery.Default, letter.stationery)
        }
    }

    @Test
    fun `recent asks for the newest skywritings first`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("posted_at.desc", request.url.parameters["order"])
                assertEquals("200", request.url.parameters["limit"])
                respond(skyLetterJson)
            }
        )
        client.use {
            val letters = SupabaseSkyRepository(client, session).recent(200)
            assertEquals(listOf("sky-1"), letters.map { it.id })
        }
    }

    @Test
    fun `an expired session reads clearly`() = runTest {
        val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.Unauthorized) })
        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseSkyRepository(client, session).recent(200)
            }
            assertEquals("Your session has expired. Sign in again.", error.message)
        }
    }
}

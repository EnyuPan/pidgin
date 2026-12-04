package ca.uwaterloo.cs346.pidgin.data.profile

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.placeById
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class SupabaseProfileRepositoryTest {
    private val session = object : SupabaseSession {
        override val accessToken: String? = "test-token"
    }
    private val profileJson =
        """[{"id":"user-123","handle":"pidgin","display_name":"Pidgin","bio":"Hello"}]"""

    @Test
    fun `create and update send and read interests`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(
                    "id,handle,display_name,bio,interests,home_city",
                    request.url.parameters["select"]
                )
                val body = Json.parseToJsonElement((request.body as TextContent).text).jsonObject
                assertEquals(
                    listOf("Art", "Music"),
                    body.getValue("interests").jsonArray.map {
                        it.jsonPrimitive.content
                    }
                )
                respond(
                    """[{"id":"user-123","handle":"pidgin","display_name":"Pidgin",""" +
                        """"bio":"Hello","interests":["Art","Music"]}]"""
                )
            }
        )
        client.use {
            val repository = SupabaseProfileRepository(client, session)
            val profile = Profile("user-123", "pidgin", "Pidgin", "Hello", listOf("Art", "Music"))
            assertEquals(profile, repository.createProfile(profile))
            assertEquals(profile, repository.updateProfile(profile))
        }
    }

    @Test
    fun `get profile sends signed in request`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/rest/v1/profiles", request.url.encodedPath)
                assertEquals("eq.user-123", request.url.parameters["id"])
                assertEquals("Bearer test-token", request.headers["Authorization"])
                respond(profileJson)
            }
        )
        client.use {
            val profile = SupabaseProfileRepository(client, session).getProfile("user-123")
            assertEquals(Profile("user-123", "pidgin", "Pidgin", "Hello"), profile)
        }
    }

    @Test
    fun `home city is parsed and unknown cities are ignored`() = runTest {
        val client = HttpClient(
            MockEngine {
                respond(
                    """[{"id":"a","handle":"aaa","display_name":"A","home_city":"waterloo"},""" +
                        """{"id":"b","handle":"bbb","display_name":"B","home_city":"atlantis"}]"""
                )
            }
        )
        client.use {
            val found = SupabaseProfileRepository(client, session).searchByHandle("", 8)
            assertEquals(placeById("waterloo"), found[0].homeCity)
            assertNull(found[1].homeCity)
        }
    }

    @Test
    fun `home city is sent as its id and cleared with null`() = runTest {
        val bodies = mutableListOf<String>()
        val client = HttpClient(
            MockEngine { request ->
                bodies += (request.body as TextContent).text
                respond(profileJson)
            }
        )
        client.use {
            val repository = SupabaseProfileRepository(client, session)
            repository.updateProfile(
                Profile("user-123", "pidgin", "Pidgin", "", homeCity = placeById("tokyo"))
            )
            repository.updateProfile(Profile("user-123", "pidgin", "Pidgin"))
        }
        assertTrue(""""home_city":"tokyo"""" in bodies[0])
        assertTrue(""""home_city":null""" in bodies[1])
    }

    @Test
    fun `missing profile returns null`() = runTest {
        val client = HttpClient(MockEngine { respond("[]") })
        client.use {
            assertNull(SupabaseProfileRepository(client, session).getProfile("user-123"))
        }
    }

    @Test
    fun `find profile by handle sends signed in request`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("eq.pidgin", request.url.parameters["handle"])
                respond(profileJson)
            }
        )
        client.use {
            assertEquals(
                Profile("user-123", "pidgin", "Pidgin", "Hello"),
                SupabaseProfileRepository(client, session).findByHandle("pidgin")
            )
        }
    }

    @Test
    fun `search by handle asks for a prefix match with underscores escaped`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("like.pidgin\\_*", request.url.parameters["handle"])
                assertEquals("handle.asc", request.url.parameters["order"])
                assertEquals("8", request.url.parameters["limit"])
                respond(profileJson)
            }
        )
        client.use {
            assertEquals(
                listOf(Profile("user-123", "pidgin", "Pidgin", "Hello")),
                SupabaseProfileRepository(client, session).searchByHandle("pidgin_", limit = 8)
            )
        }
    }

    @Test
    fun `taken handle gives friendly error`() = runTest {
        val client = HttpClient(
            MockEngine {
                respond("""{"code":"23505","message":"duplicate key"}""", HttpStatusCode.Conflict)
            }
        )
        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseProfileRepository(client, session)
                    .createProfile(Profile("user-123", "taken", "Name"))
            }
            assertEquals("That username is already taken.", error.message)
        }
    }

    @Test
    fun `update blocked by row level security fails`() = runTest {
        val client = HttpClient(MockEngine { respond("[]") })
        client.use {
            assertFailsWith<IllegalStateException> {
                SupabaseProfileRepository(client, session)
                    .updateProfile(Profile("someone-else", "handle", "Name"))
            }
        }
    }

    @Test
    fun `signed out requests are not sent`() = runTest {
        val signedOut = object : SupabaseSession {
            override val accessToken: String? = null
        }
        val client = HttpClient(MockEngine { error("Request must not be sent") })
        client.use {
            assertFailsWith<IllegalStateException> {
                SupabaseProfileRepository(client, signedOut).getProfile("user-123")
            }
        }
    }
}

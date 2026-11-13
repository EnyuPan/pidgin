package ca.uwaterloo.cs346.pidgin.data.profile

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SupabaseProfileRepositoryTest {
    private val session = object : SupabaseSession {
        override val accessToken: String? = "test-token"
    }
    private val profileJson =
        """[{"id":"user-123","handle":"pidgin","display_name":"Pidgin","bio":"Hello"}]"""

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

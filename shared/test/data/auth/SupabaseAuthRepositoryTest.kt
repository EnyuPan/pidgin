package ca.uwaterloo.cs346.pidgin.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SupabaseAuthRepositoryTest {
    private val key = "sb_publishable__RnBLA37I0T_0x_KxPOL6A_8Dl08h7i"
    private val session = """
        {"access_token":"test-token","expires_in":60,
         "user":{"id":"user-123","email":"test@example.com"}}
    """.trimIndent()

    @Test
    fun `login creates a session`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("/auth/v1/token", request.url.encodedPath)
                assertEquals("password", request.url.parameters["grant_type"])
                assertEquals(key, request.headers["apikey"])
                assertNull(request.headers["Authorization"])
                respond(session)
            }
        )
        client.use {
            val repository = SupabaseAuthRepository(client)
            repository.signIn("test@example.com", "password")
            assertEquals("user-123", repository.user.value?.id)
        }
    }

    @Test
    fun `signup creates a session`() = runTest {
        val client = HttpClient(MockEngine { respond(session) })
        client.use {
            val repository = SupabaseAuthRepository(client)
            repository.signUp("test@example.com", "password")
            assertEquals("user-123", repository.user.value?.id)
        }
    }

    @Test
    fun `signout clears local session even when server fails`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.endsWith("logout")) {
                    assertEquals("Bearer test-token", request.headers["Authorization"])
                    assertEquals("local", request.url.parameters["scope"])
                    respond("server failure", HttpStatusCode.InternalServerError)
                } else {
                    respond(session)
                }
            }
        )
        client.use {
            val repository = SupabaseAuthRepository(client)
            repository.signIn("test@example.com", "password")
            assertFailsWith<IllegalStateException> { repository.signOut() }
            assertNull(repository.user.value)
        }
    }

    @Test
    fun `failed login leaves user signed out`() = runTest {
        val client = HttpClient(
            MockEngine {
                respond("sensitive server details", HttpStatusCode.BadRequest)
            }
        )
        client.use {
            val repository = SupabaseAuthRepository(client)
            val error = assertFailsWith<IllegalStateException> {
                repository.signIn("test@example.com", "wrong")
            }
            assertEquals(
                "Authentication failed. Check your details.",
                error.message
            )
            assertNull(repository.user.value)
        }
    }
}

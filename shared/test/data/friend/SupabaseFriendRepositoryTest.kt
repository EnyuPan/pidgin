package ca.uwaterloo.cs346.pidgin.data.friend

import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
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
import kotlinx.coroutines.test.runTest

class SupabaseFriendRepositoryTest {
    private val session = object : SupabaseSession {
        override val accessToken: String? = "test-token"
    }

    @Test
    fun `friends include bios and interests for either friendship direction`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(
                    "requester:profiles!friendships_requester_id_fkey" +
                        "(id,handle,display_name,bio,interests,home_city)," +
                        "recipient:profiles!friendships_recipient_id_fkey" +
                        "(id,handle,display_name,bio,interests,home_city)",
                    request.url.parameters["select"]
                )
                respond(
                    """[{"requester":{"id":"me","handle":"me","display_name":"Me"},""" +
                        """"recipient":{"id":"a","handle":"alice","display_name":"Alice",""" +
                        """"bio":"Hello","interests":["Books","Music"]}},""" +
                        """{"requester":{"id":"b","handle":"bob","display_name":"Bob",""" +
                        """"bio":"","interests":null},""" +
                        """"recipient":{"id":"me","handle":"me","display_name":"Me"}}]"""
                )
            }
        )
        client.use {
            assertEquals(
                listOf(
                    Profile("a", "alice", "Alice", "Hello", listOf("Books", "Music")),
                    Profile("b", "bob", "Bob")
                ),
                SupabaseFriendRepository(client, session).getFriends("me")
            )
        }
    }

    @Test
    fun `pending requests include sent and received requests`() = runTest {
        val response = """
            [
              {
                "id":"sent-id",
                "requester":{"id":"me","handle":"myself","display_name":"Me","bio":""},
                "recipient":{"id":"sent-to","handle":"outgoing","display_name":"Outgoing","bio":""}
              },
              {
                "id":"received-id",
                "requester":{"id":"sent-by","handle":"incoming","display_name":"Incoming","bio":""},
                "recipient":{"id":"me","handle":"myself","display_name":"Me","bio":""}
              }
            ]
        """.trimIndent()
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("eq.pending", request.url.parameters["status"])
                assertEquals(
                    "(requester_id.eq.me,recipient_id.eq.me)",
                    request.url.parameters["or"]
                )
                respond(response)
            }
        )

        client.use {
            assertEquals(
                listOf(
                    FriendRequest("sent-id", Profile("sent-to", "outgoing", "Outgoing"), true),
                    FriendRequest(
                        "received-id",
                        Profile("sent-by", "incoming", "Incoming"),
                        false
                    )
                ),
                SupabaseFriendRepository(client, session).getPendingRequests("me")
            )
        }
    }

    @Test
    fun `accepting a request updates its status`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Patch, request.method)
                assertEquals("eq.request-id", request.url.parameters["id"])
                assertEquals("eq.pending", request.url.parameters["status"])
                assertEquals("return=representation", request.headers["Prefer"])
                assertEquals("""{"status":"accepted"}""", (request.body as TextContent).text)
                respond("""[{"id":"request-id"}]""")
            }
        )

        client.use {
            SupabaseFriendRepository(client, session)
                .respondToRequest("request-id", FriendRequestResponse.Accept)
        }
    }

    @Test
    fun `declining a request updates its status`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals("""{"status":"declined"}""", (request.body as TextContent).text)
                respond("""[{"id":"request-id"}]""")
            }
        )

        client.use {
            SupabaseFriendRepository(client, session)
                .respondToRequest("request-id", FriendRequestResponse.Decline)
        }
    }

    @Test
    fun `responding to request with no updated row fails`() = runTest {
        val client = HttpClient(MockEngine { respond("[]") })

        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseFriendRepository(client, session)
                    .respondToRequest("request-id", FriendRequestResponse.Accept)
            }
            assertEquals("This friend request is no longer pending. Please refresh.", error.message)
        }
    }

    @Test
    fun `removing friend deletes accepted relationship in either direction`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Delete, request.method)
                assertEquals("eq.accepted", request.url.parameters["status"])
                assertEquals(
                    "(and(requester_id.eq.me,recipient_id.eq.friend)," +
                        "and(requester_id.eq.friend,recipient_id.eq.me))",
                    request.url.parameters["or"]
                )
                assertEquals("return=representation", request.headers["Prefer"])
                respond("""[{"id":"friendship-id"}]""")
            }
        )

        client.use {
            SupabaseFriendRepository(client, session).removeFriend("me", "friend")
        }
    }

    @Test
    fun `withdrawing request deletes only own pending request`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Delete, request.method)
                assertEquals("eq.request-id", request.url.parameters["id"])
                assertEquals("eq.me", request.url.parameters["requester_id"])
                assertEquals("eq.pending", request.url.parameters["status"])
                respond("""[{"id":"request-id"}]""")
            }
        )

        client.use {
            SupabaseFriendRepository(client, session).withdrawFriendRequest("me", "request-id")
        }
    }

    @Test
    fun `deleting a relationship with no matching row fails`() = runTest {
        val client = HttpClient(MockEngine { respond("[]") })

        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseFriendRepository(client, session).removeFriend("me", "friend")
            }
            assertEquals("This friendship no longer exists. Please refresh.", error.message)
        }
    }

    @Test
    fun `friend request inserts pending relationship with signed in token`() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("/rest/v1/friendships", request.url.encodedPath)
                assertEquals("return=minimal", request.headers["Prefer"])
                assertEquals("Bearer test-token", request.headers["Authorization"])
                assertEquals(
                    """{"requester_id":"me","recipient_id":"friend","status":"pending"}""",
                    (request.body as TextContent).text
                )
                respond("", HttpStatusCode.Created)
            }
        )

        client.use {
            SupabaseFriendRepository(client, session).createFriendRequest("me", "friend")
        }
    }

    @Test
    fun `duplicate friendship is reported clearly`() = runTest {
        val client = HttpClient(
            MockEngine {
                respond(
                    """{"code":"23505","message":"duplicate key"}""",
                    HttpStatusCode.Conflict
                )
            }
        )

        client.use {
            val error = assertFailsWith<IllegalStateException> {
                SupabaseFriendRepository(client, session).createFriendRequest("me", "friend")
            }
            assertEquals(
                "A friend request is already pending, or you are already friends.",
                error.message
            )
        }
    }

    @Test
    fun `accepted friendships return the other profile`() = runTest {
        val response = """
            [{
              "requester":{"id":"me","handle":"myself","display_name":"Me","bio":""},
              "recipient":{"id":"friend","handle":"pigeon","display_name":"Pigeon","bio":"Hello"}
            }]
        """.trimIndent()
        val client = HttpClient(
            MockEngine { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("/rest/v1/friendships", request.url.encodedPath)
                assertEquals("eq.accepted", request.url.parameters["status"])
                assertEquals(
                    "(requester_id.eq.me,recipient_id.eq.me)",
                    request.url.parameters["or"]
                )
                assertEquals("Bearer test-token", request.headers["Authorization"])
                respond(response)
            }
        )

        client.use {
            assertEquals(
                listOf(Profile("friend", "pigeon", "Pigeon", "Hello")),
                SupabaseFriendRepository(client, session).getFriends("me")
            )
        }
    }

    @Test
    fun `friendship response picks requester when current profile is recipient`() = runTest {
        val response = """
            [{
              "requester":{"id":"friend","handle":"pigeon","display_name":"Pigeon","bio":""},
              "recipient":{"id":"me","handle":"myself","display_name":"Me","bio":""}
            }]
        """.trimIndent()
        val client = HttpClient(MockEngine { respond(response) })

        client.use {
            assertEquals(
                Profile("friend", "pigeon", "Pigeon"),
                SupabaseFriendRepository(client, session).getFriends("me").single()
            )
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
                SupabaseFriendRepository(client, session).getFriends("me")
            }
            assertEquals(
                "Could not load your friends. Check your connection and try again.",
                error.message
            )
        }
    }
}

package ca.uwaterloo.cs346.pidgin.data.friend

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRepository
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequest
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRequestResponse
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseFriendRepository(
    private val client: HttpClient,
    private val session: SupabaseSession
) : FriendRepository {
    private val friendshipsUrl = "${SupabaseConfig.PROJECT_URL}/rest/v1/friendships"

    override suspend fun getFriends(profileId: String): List<Profile> {
        val response = client.get(friendshipsUrl) {
            signedIn()
            parameter("select", PROFILE_SELECT)
            parameter("status", "eq.accepted")
            parameter("or", "(requester_id.eq.$profileId,recipient_id.eq.$profileId)")
            parameter("order", "created_at.desc")
        }
        return rows(response, profileId)
    }

    override suspend fun getPendingRequests(profileId: String): List<FriendRequest> {
        val response = client.get(friendshipsUrl) {
            signedIn()
            parameter("select", REQUEST_SELECT)
            parameter("status", "eq.pending")
            parameter("or", "(requester_id.eq.$profileId,recipient_id.eq.$profileId)")
            parameter("order", "created_at.desc")
        }
        return requestRows(response, profileId)
    }

    override suspend fun createFriendRequest(requesterId: String, recipientId: String) {
        val response = client.post(friendshipsUrl) {
            signedIn()
            header("Prefer", "return=minimal")
            setBody(
                buildJsonObject {
                    put("requester_id", requesterId)
                    put("recipient_id", recipientId)
                    put("status", "pending")
                }.toString()
            )
        }
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when {
                errorCode(body) == UNIQUE_VIOLATION ->
                    "A friend request is already pending, or you are already friends."
                response.status.value == 401 || response.status.value == 403 ->
                    "Your session has expired. Sign in again."
                else -> "Could not send the friend request. Check your connection and try again."
            }
        }
    }

    override suspend fun respondToRequest(requestId: String, response: FriendRequestResponse) {
        val status = when (response) {
            FriendRequestResponse.Accept -> "accepted"
            FriendRequestResponse.Decline -> "declined"
        }
        val result = client.patch(friendshipsUrl) {
            signedIn()
            parameter("id", "eq.$requestId")
            parameter("status", "eq.pending")
            parameter("select", "id")
            header("Prefer", "return=representation")
            setBody("""{"status":"$status"}""")
        }
        val body = result.bodyAsText()
        check(result.status.value in 200..299) {
            when (result.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not update the friend request. Try again."
            }
        }
        check(Json.parseToJsonElement(body).jsonArray.isNotEmpty()) {
            "This friend request is no longer pending. Please refresh."
        }
    }

    override suspend fun removeFriend(profileId: String, friendId: String) {
        val response = client.delete(friendshipsUrl) {
            signedIn()
            parameter("status", "eq.accepted")
            parameter(
                "or",
                "(and(requester_id.eq.$profileId,recipient_id.eq.$friendId)," +
                    "and(requester_id.eq.$friendId,recipient_id.eq.$profileId))"
            )
            parameter("select", "id")
            header("Prefer", "return=representation")
        }
        checkDeleted(response, "This friendship no longer exists. Please refresh.")
    }

    override suspend fun withdrawFriendRequest(requesterId: String, requestId: String) {
        val response = client.delete(friendshipsUrl) {
            signedIn()
            parameter("id", "eq.$requestId")
            parameter("requester_id", "eq.$requesterId")
            parameter("status", "eq.pending")
            parameter("select", "id")
            header("Prefer", "return=representation")
        }
        checkDeleted(response, "This friend request can no longer be withdrawn. Please refresh.")
    }

    private suspend fun checkDeleted(response: HttpResponse, emptyMessage: String) {
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not update your friendships. Try again."
            }
        }
        check(Json.parseToJsonElement(body).jsonArray.isNotEmpty()) { emptyMessage }
    }

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
        contentType(ContentType.Application.Json)
    }

    private fun errorCode(body: String) = runCatching {
        Json.parseToJsonElement(body).jsonObject.string("code")
    }.getOrNull()

    private suspend fun rows(response: HttpResponse, profileId: String): List<Profile> {
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not load your friends. Check your connection and try again."
            }
        }
        return Json.parseToJsonElement(body).jsonArray.map { row ->
            val relationship = row.jsonObject
            val requester = checkNotNull(relationship["requester"]?.jsonObject)
                .toProfile()
            val recipient = checkNotNull(relationship["recipient"]?.jsonObject)
                .toProfile()
            when (profileId) {
                requester.id -> recipient
                recipient.id -> requester
                else -> error("Friendship response did not include the requested profile.")
            }
        }
    }

    private suspend fun requestRows(
        response: HttpResponse,
        profileId: String
    ): List<FriendRequest> {
        val body = response.bodyAsText()
        check(response.status.value in 200..299) {
            when (response.status.value) {
                401, 403 -> "Your session has expired. Sign in again."
                else -> "Could not load friend requests. Check your connection and try again."
            }
        }
        return Json.parseToJsonElement(body).jsonArray.map { row ->
            val relationship = row.jsonObject
            val requester = checkNotNull(relationship["requester"]?.jsonObject).toProfile()
            val recipient = checkNotNull(relationship["recipient"]?.jsonObject).toProfile()
            when (profileId) {
                requester.id -> FriendRequest(
                    id = checkNotNull(relationship.string("id")),
                    otherProfile = recipient,
                    sentByMe = true
                )
                recipient.id -> FriendRequest(
                    id = checkNotNull(relationship.string("id")),
                    otherProfile = requester,
                    sentByMe = false
                )
                else -> error("Friend request response did not include the requested profile.")
            }
        }
    }

    private fun JsonObject.toProfile() = Profile(
        id = checkNotNull(string("id")),
        handle = checkNotNull(string("handle")),
        displayName = checkNotNull(string("display_name")),
        bio = string("bio").orEmpty(),
        interests = this["interests"]?.takeUnless { it is kotlinx.serialization.json.JsonNull }
            ?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
    )

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private companion object {
        const val UNIQUE_VIOLATION = "23505"
        const val PROFILE_SELECT =
            "requester:profiles!friendships_requester_id_fkey" +
                "(id,handle,display_name,bio,interests)," +
                "recipient:profiles!friendships_recipient_id_fkey(id,handle,display_name,bio,interests)"
        const val REQUEST_SELECT =
            "id,requester:profiles!friendships_requester_id_fkey(id,handle,display_name,bio)," +
                "recipient:profiles!friendships_recipient_id_fkey(id,handle,display_name,bio)"
    }
}

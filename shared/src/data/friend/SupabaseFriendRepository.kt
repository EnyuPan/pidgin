package ca.uwaterloo.cs346.pidgin.data.friend

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.friend.FriendRepository
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
        contentType(ContentType.Application.Json)
    }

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

    private fun JsonObject.toProfile() = Profile(
        id = checkNotNull(string("id")),
        handle = checkNotNull(string("handle")),
        displayName = checkNotNull(string("display_name")),
        bio = string("bio").orEmpty()
    )

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private companion object {
        const val PROFILE_SELECT =
            "requester:profiles!friendships_requester_id_fkey(id,handle,display_name,bio)," +
                "recipient:profiles!friendships_recipient_id_fkey(id,handle,display_name,bio)"
    }
}

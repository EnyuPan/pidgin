package ca.uwaterloo.cs346.pidgin.data.profile

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.letter.placeById
import ca.uwaterloo.cs346.pidgin.domain.profile.Profile
import ca.uwaterloo.cs346.pidgin.domain.profile.ProfileRepository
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseProfileRepository(
    private val client: HttpClient,
    private val session: SupabaseSession
) : ProfileRepository {
    private val profilesUrl = "${SupabaseConfig.PROJECT_URL}/rest/v1/profiles"

    override suspend fun getProfile(id: String): Profile? {
        val response = client.get(profilesUrl) {
            signedIn()
            parameter("id", "eq.$id")
            parameter("select", COLUMNS)
        }
        return rows(response).firstOrNull()
    }

    override suspend fun findByHandle(handle: String): Profile? {
        val response = client.get(profilesUrl) {
            signedIn()
            parameter("handle", "eq.$handle")
            parameter("select", COLUMNS)
        }
        return rows(response).firstOrNull()
    }

    override suspend fun searchByHandle(handlePrefix: String, limit: Int): List<Profile> {
        val response = client.get(profilesUrl) {
            signedIn()
            // Underscores are literal in a handle but wildcards in a like pattern.
            parameter("handle", "like.${handlePrefix.replace("_", "\\_")}*")
            parameter("order", "handle.asc")
            parameter("limit", limit.toString())
            parameter("select", COLUMNS)
        }
        return rows(response)
    }

    override suspend fun createProfile(profile: Profile): Profile {
        val response = client.post(profilesUrl) {
            signedIn()
            parameter("select", COLUMNS)
            setBody(profile.toJson(includeId = true))
        }
        return rows(response).single()
    }

    override suspend fun updateProfile(profile: Profile): Profile {
        val response = client.patch(profilesUrl) {
            signedIn()
            parameter("id", "eq.${profile.id}")
            parameter("select", COLUMNS)
            setBody(profile.toJson(includeId = false))
        }
        // RLS hides rows the user may not change, which shows up as an empty result.
        return checkNotNull(rows(response).firstOrNull()) { "Could not update your profile." }
    }

    private fun HttpRequestBuilder.signedIn() {
        val token = checkNotNull(session.accessToken) { "Sign in first." }
        header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
        header("Authorization", "Bearer $token")
        // Ask PostgREST to send back the saved row so we see database defaults.
        header("Prefer", "return=representation")
        contentType(ContentType.Application.Json)
    }

    private suspend fun rows(response: HttpResponse): List<Profile> {
        val body = response.bodyAsText()
        // Do not expose raw server responses in UI/logs; map known errors instead.
        check(response.status.value in 200..299) {
            when (errorCode(body)) {
                UNIQUE_VIOLATION -> "That username is already taken."
                CHECK_VIOLATION -> "That username, name, or bio is not allowed."
                else -> when (response.status.value) {
                    401, 403 -> "Your session has expired. Sign in again."
                    else -> "Could not reach your profile. Try again."
                }
            }
        }
        return Json.parseToJsonElement(body).jsonArray.map { it.jsonObject.toProfile() }
    }

    private fun errorCode(body: String) = runCatching {
        Json.parseToJsonElement(body).jsonObject.string("code")
    }.getOrNull()

    private fun Profile.toJson(includeId: Boolean) = buildJsonObject {
        if (includeId) put("id", id)
        put("handle", handle)
        put("display_name", displayName)
        put("bio", bio)
        put("interests", buildJsonArray { interests.forEach { add(JsonPrimitive(it)) } })
        // JsonNull (not an omitted key) so that clearing the city clears the column.
        if (homeCity == null) put("home_city", JsonNull) else put("home_city", homeCity.id)
    }.toString()

    private fun JsonObject.toProfile() = Profile(
        id = checkNotNull(string("id")),
        handle = checkNotNull(string("handle")),
        displayName = checkNotNull(string("display_name")),
        bio = string("bio").orEmpty(),
        interests = this["interests"]?.takeUnless { it is kotlinx.serialization.json.JsonNull }
            ?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
        homeCity = placeById(string("home_city"))
    )

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull

    private companion object {
        const val COLUMNS = "id,handle,display_name,bio,interests,home_city"

        // Postgres error codes returned by PostgREST.
        const val UNIQUE_VIOLATION = "23505"
        const val CHECK_VIOLATION = "23514"
    }
}

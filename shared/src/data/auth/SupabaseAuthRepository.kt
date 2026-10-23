package ca.uwaterloo.cs346.pidgin.data.auth

import ca.uwaterloo.cs346.pidgin.data.SupabaseConfig
import ca.uwaterloo.cs346.pidgin.data.SupabaseSession
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthRepository
import ca.uwaterloo.cs346.pidgin.domain.auth.AuthUser
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

fun authHttpClient() = HttpClient {
    install(HttpTimeout) { requestTimeoutMillis = 20_000 }
}

class SupabaseAuthRepository(private val client: HttpClient) :
    AuthRepository,
    SupabaseSession {
    private val currentUser = MutableStateFlow<AuthUser?>(null)
    override val user = currentUser.asStateFlow()
    private var token: String? = null
    override val accessToken get() = token
    private val projectUrl = SupabaseConfig.PROJECT_URL
    private val publishableKey = SupabaseConfig.PUBLISHABLE_KEY

    override suspend fun signIn(email: String, password: String) {
        val body = authenticate("token?grant_type=password", email, password)
        acceptSession(body)
    }

    override suspend fun signUp(email: String, password: String) {
        val body = authenticate("signup", email, password)
        acceptSession(body)
    }

    private suspend fun authenticate(path: String, email: String, password: String): JsonObject {
        val response = client.post("$projectUrl/auth/v1/$path") {
            header("apikey", publishableKey)
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("email", email)
                    put("password", password)
                }.toString()
            )
        }
        // Do not expose raw server responses, credentials, or tokens in UI/logs.
        check(response.status.value in 200..299) {
            when (response.status.value) {
                400, 401, 422 -> "Authentication failed. Check your details."
                429 -> "Too many attempts. Please try again later."
                else -> "Cannot authenticate. Check the project settings and try again."
            }
        }
        return Json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    private fun acceptSession(body: JsonObject) {
        val accessToken = checkNotNull(body.string("access_token"))
        val account = checkNotNull(body["user"]).jsonObject
        val id = checkNotNull(account.string("id"))
        token = accessToken
        currentUser.value = AuthUser(id, account.string("email").orEmpty())
    }

    private fun clearSession() {
        token = null
        currentUser.value = null
    }

    override suspend fun signOut() {
        val previousToken = token
        clearSession()
        if (previousToken == null) return
        val response = client.post("$projectUrl/auth/v1/logout?scope=local") {
            header("apikey", publishableKey)
            header("Authorization", "Bearer $previousToken")
        }
        check(response.status.value in 200..299 || response.status.value == 401) {
            "Signed out locally; server sign-out failed."
        }
    }

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull
}

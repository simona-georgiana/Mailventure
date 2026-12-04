package com.mailventure.app.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** A failed request with a message that can be shown to the user. */
class ApiException(
    val status: Int,
    override val message: String,
) : Exception(message)

/**
 * A very small Supabase client built directly on the REST API. It covers the
 * pieces Mailventure needs: email/password auth and PostgREST table/RPC calls.
 *
 * Keeping this thin makes the security model easy to see: the app never holds a
 * service key, and every read is still filtered by row-level security.
 */
class SupabaseClient(
    private val baseUrl: String = SupabaseConfig.URL,
    private val anonKey: String = SupabaseConfig.ANON_KEY,
    private val http: HttpClient = createPlatformHttpClient(),
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    suspend fun signUp(email: String, password: String): AuthSessionDto {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString()
        val text = request(HttpMethod.Post, "/auth/v1/signup", null, body)
        val root = MailventureJson.parseToJsonElement(text).jsonObject
        if (root["access_token"] == null) {
            throw ApiException(
                400,
                "Email confirmation is still enabled on the project. Disable it in " +
                    "Authentication > Providers > Email.",
            )
        }
        return MailventureJson.decodeFromString(text)
    }

    suspend fun signIn(email: String, password: String): AuthSessionDto {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString()
        val text = request(
            HttpMethod.Post,
            "/auth/v1/token?grant_type=password",
            null,
            body,
        )
        return MailventureJson.decodeFromString(text)
    }

    suspend fun refresh(refreshToken: String): AuthSessionDto {
        val body = buildJsonObject {
            put("refresh_token", refreshToken)
        }.toString()
        val text = request(
            HttpMethod.Post,
            "/auth/v1/token?grant_type=refresh_token",
            null,
            body,
        )
        return MailventureJson.decodeFromString(text)
    }

    suspend fun signOut(accessToken: String) {
        request(HttpMethod.Post, "/auth/v1/logout", accessToken, null)
    }

    suspend fun get(path: String, accessToken: String): String =
        request(HttpMethod.Get, path, accessToken, null)

    suspend fun post(path: String, accessToken: String, body: String): String =
        request(
            HttpMethod.Post,
            path,
            accessToken,
            body,
            extraHeaders = mapOf("Prefer" to "return=representation"),
        )

    suspend fun patch(path: String, accessToken: String, body: String): String =
        request(
            HttpMethod.Patch,
            path,
            accessToken,
            body,
            extraHeaders = mapOf("Prefer" to "return=representation"),
        )

    suspend fun rpc(name: String, accessToken: String, body: String): String =
        request(HttpMethod.Post, "/rest/v1/rpc/$name", accessToken, body)

    fun close() {
        http.close()
    }

    private suspend fun request(
        method: HttpMethod,
        path: String,
        accessToken: String?,
        body: String?,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        val response = http.request("$baseUrl$path") {
            this.method = method
            header("apikey", anonKey)
            accept(ContentType.Application.Json)
            if (accessToken != null) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            extraHeaders.forEach { (key, value) -> header(key, value) }
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
        val text = response.bodyAsText()
        if (response.status.value !in 200..299) {
            throw ApiException(response.status.value, parseError(text))
        }
        return text
    }

    private fun parseError(text: String): String {
        if (text.isBlank()) return "The server returned an empty response."
        return runCatching {
            val root = MailventureJson.parseToJsonElement(text).jsonObject
            root["message"]?.jsonPrimitive?.contentOrNull
                ?: root["error_description"]?.jsonPrimitive?.contentOrNull
                ?: root["msg"]?.jsonPrimitive?.contentOrNull
                ?: root["error"]?.jsonPrimitive?.contentOrNull
                ?: text
        }.getOrDefault(text)
    }
}

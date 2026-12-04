package com.mailventure.app

import com.mailventure.app.data.remote.ApiException
import com.mailventure.app.data.remote.SupabaseClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SupabaseClientTest {

    private val sessionJson = """
        {
          "access_token": "access-123",
          "refresh_token": "refresh-456",
          "expires_in": 3600,
          "user": { "id": "user-1", "email": "amelia@example.com" }
        }
    """.trimIndent()

    private fun jsonHeaders() =
        headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun signInSendsCredentialsAndParsesSession() = runTest {
        var capturedUrl = ""
        var capturedApiKey = ""
        var capturedBody = ""

        val engine = MockEngine { request ->
            capturedUrl = request.url.toString()
            capturedApiKey = request.headers["apikey"].orEmpty()
            capturedBody = (request.body as TextContent).text
            respond(sessionJson, HttpStatusCode.OK, jsonHeaders())
        }
        val client = SupabaseClient(
            baseUrl = "https://demo.supabase.co",
            anonKey = "anon-key",
            http = HttpClient(engine),
        )

        val session = client.signIn("amelia@example.com", "secret1")

        assertEquals(
            "https://demo.supabase.co/auth/v1/token?grant_type=password",
            capturedUrl,
        )
        assertEquals("anon-key", capturedApiKey)
        assertTrue(capturedBody.contains("amelia@example.com"))
        assertEquals("access-123", session.accessToken)
        assertEquals("refresh-456", session.refreshToken)
        assertEquals("user-1", session.user.id)
    }

    @Test
    fun authenticatedGetSendsBearerToken() = runTest {
        var authorization = ""
        val engine = MockEngine { request ->
            authorization = request.headers[HttpHeaders.Authorization].orEmpty()
            respond("[]", HttpStatusCode.OK, jsonHeaders())
        }
        val client = SupabaseClient(
            baseUrl = "https://demo.supabase.co",
            anonKey = "anon-key",
            http = HttpClient(engine),
        )

        client.get("/rest/v1/profiles?select=id", "token-1")

        assertEquals("Bearer token-1", authorization)
    }

    @Test
    fun surfacesServerErrorMessage() = runTest {
        val engine = MockEngine {
            respond(
                """{"message":"Invalid login credentials"}""",
                HttpStatusCode.BadRequest,
                jsonHeaders(),
            )
        }
        val client = SupabaseClient(
            baseUrl = "https://demo.supabase.co",
            anonKey = "anon-key",
            http = HttpClient(engine),
        )

        val error = assertFailsWith<ApiException> {
            client.signIn("amelia@example.com", "wrong")
        }

        assertEquals(400, error.status)
        assertEquals("Invalid login credentials", error.message)
    }
}

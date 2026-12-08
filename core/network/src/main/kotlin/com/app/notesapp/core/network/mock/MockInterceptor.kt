package com.app.notesapp.core.network.mock

import com.app.notesapp.core.network.NetworkConfig
import com.app.notesapp.core.network.dto.ErrorResponse
import com.app.notesapp.core.network.dto.LoginRequest
import com.app.notesapp.core.network.dto.NoteDto
import com.app.notesapp.core.network.dto.NotesChangesResponse
import com.app.notesapp.core.network.dto.RefreshRequest
import com.app.notesapp.core.network.dto.TokenResponse
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import javax.inject.Inject
import kotlin.random.Random

/**
 * Answers HTTP requests locally instead of going to the internet, so the whole network
 * stack (Retrofit, serialization, auth headers, token refresh, error mapping) runs for real.
 * Adds 300-900 ms latency and random 503s so loading and retry paths are visible.
 */
internal class MockInterceptor @Inject constructor(
    private val backend: MockBackend,
    private val json: Json,
    private val config: NetworkConfig,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        Thread.sleep(Random.nextLong(MIN_LATENCY_MS, MAX_LATENCY_MS))

        val path = request.url.encodedPath.substringAfter("/api/v1/")
        val method = request.method

        return when {
            method == "POST" && path == "auth/login" -> login(request)
            method == "POST" && path == "auth/refresh" -> refresh(request)
            !backend.isAccessTokenValid(request.header("Authorization")) ->
                request.error(401, "unauthorized", "Access token missing or expired")
            Random.nextDouble() < config.mockFailureRate ->
                request.error(503, "unavailable", "Simulated outage, please retry")
            method == "GET" && path == "notes" -> getChanges(request)
            method == "PUT" && path.startsWith("notes/") -> upsert(request)
            method == "DELETE" && path.startsWith("notes/") -> {
                backend.delete(path.removePrefix("notes/"))
                request.respond(204, "")
            }
            else -> request.error(404, "not_found", "No mock for $method /$path")
        }
    }

    private fun login(request: Request): Response {
        val body = json.decodeFromString<LoginRequest>(request.bodyString())
        if (!backend.checkCredentials(body.email, body.password)) {
            return request.error(401, "invalid_credentials", "Email or password is incorrect")
        }
        return request.respond(200, json.encodeToString(TokenResponse.serializer(), tokens(withUser = true)))
    }

    private fun refresh(request: Request): Response {
        val body = json.decodeFromString<RefreshRequest>(request.bodyString())
        if (!backend.isRefreshTokenValid(body.refreshToken)) {
            return request.error(401, "invalid_refresh_token", "Please sign in again")
        }
        return request.respond(200, json.encodeToString(TokenResponse.serializer(), tokens(withUser = false)))
    }

    private fun getChanges(request: Request): Response {
        val since = request.url.queryParameter("since")?.toLongOrNull() ?: 0L
        val (notes, deleted) = backend.changesSince(since)
        val response = NotesChangesResponse(notes, deleted, serverTime = System.currentTimeMillis())
        return request.respond(200, json.encodeToString(NotesChangesResponse.serializer(), response))
    }

    private fun upsert(request: Request): Response {
        val saved = backend.upsert(json.decodeFromString<NoteDto>(request.bodyString()))
        return request.respond(200, json.encodeToString(NoteDto.serializer(), saved))
    }

    private fun tokens(withUser: Boolean): TokenResponse {
        val (access, ttl) = backend.issueAccessToken()
        return TokenResponse(
            accessToken = access,
            refreshToken = backend.issueRefreshToken(),
            expiresInSeconds = ttl,
            user = if (withUser) backend.demoUser else null,
        )
    }

    private fun Request.bodyString(): String =
        Buffer().also { body?.writeTo(it) }.readUtf8()

    private fun Request.error(code: Int, errorCode: String, message: String): Response =
        respond(code, json.encodeToString(ErrorResponse.serializer(), ErrorResponse(errorCode, message)))

    private fun Request.respond(code: Int, body: String): Response =
        Response.Builder()
            .request(this)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Mock error")
            .body(body.toResponseBody(JSON))
            .build()

    private companion object {
        const val MIN_LATENCY_MS = 300L
        const val MAX_LATENCY_MS = 900L
        val JSON = "application/json".toMediaType()
    }
}

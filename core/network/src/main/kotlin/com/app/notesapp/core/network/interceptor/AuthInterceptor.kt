package com.app.notesapp.core.network.interceptor

import com.app.notesapp.core.datastore.SessionStore
import com.app.notesapp.core.network.api.AuthApi
import com.app.notesapp.core.network.dto.RefreshRequest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * 1. Adds `Authorization: Bearer <token>` to every request.
 * 2. Refreshes the token *before* sending if it is about to expire (saves a round trip).
 * 3. If the server still answers 401, refreshes once and retries the request.
 *
 * A Mutex makes parallel requests wait for a single refresh instead of each starting one.
 * OkHttp interceptors run on background threads, so runBlocking here is safe.
 */
@Singleton
internal class AuthInterceptor @Inject constructor(
    private val sessionStore: SessionStore,
    // Provider breaks the cycle: AuthApi's client doesn't use this interceptor, but is built lazily.
    private val authApi: Provider<AuthApi>,
) : Interceptor {

    private val refreshMutex = Mutex()

    override fun intercept(chain: Interceptor.Chain): Response {
        val session = runBlocking { sessionStore.current() }
            ?: return chain.proceed(chain.request())

        val token = if (session.expiresAtEpochMillis - System.currentTimeMillis() < REFRESH_MARGIN_MS) {
            runBlocking { refreshToken(staleToken = session.accessToken) } ?: session.accessToken
        } else {
            session.accessToken
        }

        val response = chain.proceed(chain.request().withToken(token))
        if (response.code != HTTP_UNAUTHORIZED) return response

        val newToken = runBlocking { refreshToken(staleToken = token) } ?: return response
        response.close()
        return chain.proceed(chain.request().withToken(newToken))
    }

    /** Returns a fresh access token, or null if refresh failed (user must sign in again). */
    private suspend fun refreshToken(staleToken: String): String? = refreshMutex.withLock {
        val current = sessionStore.current() ?: return null
        // Another request refreshed while we waited for the lock.
        if (current.accessToken != staleToken) return current.accessToken

        return runCatching { authApi.get().refresh(RefreshRequest(current.refreshToken)) }
            .onSuccess { tokens ->
                sessionStore.updateTokens(
                    accessToken = tokens.accessToken,
                    refreshToken = tokens.refreshToken,
                    expiresAtEpochMillis = System.currentTimeMillis() + tokens.expiresInSeconds * 1000,
                )
                Timber.i("Access token refreshed")
            }
            .onFailure { Timber.w(it, "Token refresh failed") }
            .getOrNull()
            ?.accessToken
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val REFRESH_MARGIN_MS = 30_000L
    }
}

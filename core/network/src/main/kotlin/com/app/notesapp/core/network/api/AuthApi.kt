package com.app.notesapp.core.network.api

import com.app.notesapp.core.network.dto.LoginRequest
import com.app.notesapp.core.network.dto.RefreshRequest
import com.app.notesapp.core.network.dto.TokenResponse
import retrofit2.http.Body
import retrofit2.http.POST

/** Unauthenticated endpoints. Uses its own OkHttp client so refresh can't loop on itself. */
interface AuthApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): TokenResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): TokenResponse
}

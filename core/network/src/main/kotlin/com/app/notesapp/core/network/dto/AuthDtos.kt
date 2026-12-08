package com.app.notesapp.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val user: UserDto? = null,
)

@Serializable
data class UserDto(val id: String, val name: String, val email: String)

@Serializable
data class ErrorResponse(val code: String, val message: String)

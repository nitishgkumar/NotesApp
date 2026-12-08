package com.app.notesapp.core.datastore

data class AuthSession(
    val userId: String,
    val name: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochMillis: Long,
)

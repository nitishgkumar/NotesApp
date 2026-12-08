package com.app.notesapp.core.domain.repository

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** Emits the signed-in user, or null when signed out. Drives the start destination. */
    fun observeCurrentUser(): Flow<User?>
    suspend fun login(email: String, password: String): AppResult<User>

    /** Clears the session, all local notes and pending background work. */
    suspend fun logout()
}

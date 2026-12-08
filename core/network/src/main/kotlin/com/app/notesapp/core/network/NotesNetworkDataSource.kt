package com.app.notesapp.core.network

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.network.api.AuthApi
import com.app.notesapp.core.network.api.NotesApi
import com.app.notesapp.core.network.dto.LoginRequest
import com.app.notesapp.core.network.dto.NoteDto
import com.app.notesapp.core.network.dto.NotesChangesResponse
import com.app.notesapp.core.network.dto.TokenResponse
import javax.inject.Inject

/**
 * What the data layer sees of the network. An interface, so repositories are unit-tested
 * with a fake instead of Retrofit.
 */
interface NotesNetworkDataSource {
    suspend fun login(email: String, password: String): AppResult<TokenResponse>
    suspend fun getChanges(sinceEpochMillis: Long): AppResult<NotesChangesResponse>
    suspend fun upsert(note: NoteDto): AppResult<NoteDto>
    suspend fun delete(id: String): AppResult<Unit>
}

internal class RetrofitNotesNetworkDataSource @Inject constructor(
    private val authApi: AuthApi,
    private val notesApi: NotesApi,
) : NotesNetworkDataSource {
    override suspend fun login(email: String, password: String) =
        safeApiCall { authApi.login(LoginRequest(email, password)) }

    override suspend fun getChanges(sinceEpochMillis: Long) =
        safeApiCall { notesApi.getChanges(sinceEpochMillis) }

    override suspend fun upsert(note: NoteDto) =
        safeApiCall { notesApi.upsert(note.id, note) }

    override suspend fun delete(id: String) =
        safeApiCall { notesApi.delete(id) }
}

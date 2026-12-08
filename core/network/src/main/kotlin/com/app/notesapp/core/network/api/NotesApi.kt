package com.app.notesapp.core.network.api

import com.app.notesapp.core.network.dto.NoteDto
import com.app.notesapp.core.network.dto.NotesChangesResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface NotesApi {
    @GET("notes")
    suspend fun getChanges(@Query("since") sinceEpochMillis: Long): NotesChangesResponse

    /** PUT is idempotent: retrying after a timeout can't create duplicates. */
    @PUT("notes/{id}")
    suspend fun upsert(@Path("id") id: String, @Body note: NoteDto): NoteDto

    @DELETE("notes/{id}")
    suspend fun delete(@Path("id") id: String)
}

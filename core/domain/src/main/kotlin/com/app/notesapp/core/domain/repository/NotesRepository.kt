package com.app.notesapp.core.domain.repository

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.model.Note
import kotlinx.coroutines.flow.Flow

/**
 * Contract owned by the domain layer; :core:data provides the implementation.
 * Reads are Flows of local data, so the UI updates automatically after any write or sync.
 */
interface NotesRepository {
    fun observeNotes(): Flow<List<Note>>
    fun observeNote(id: String): Flow<Note?>
    suspend fun upsert(note: Note): AppResult<Unit>
    suspend fun delete(id: String): AppResult<Unit>
    suspend fun restore(id: String): AppResult<Unit>
    suspend fun sync(): AppResult<Unit>
}

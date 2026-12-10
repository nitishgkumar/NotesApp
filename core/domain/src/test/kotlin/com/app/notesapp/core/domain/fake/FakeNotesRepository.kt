package com.app.notesapp.core.domain.fake

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory repository: a fake (real behaviour) rather than a mock (scripted answers). */
class FakeNotesRepository(initial: List<Note> = emptyList()) : NotesRepository {
    private val notes = MutableStateFlow(initial.associateBy { it.id })
    private val deleted = mutableMapOf<String, Note>()

    override fun observeNotes(): Flow<List<Note>> = notes.map { it.values.toList() }
    override fun observeNote(id: String): Flow<Note?> = notes.map { it[id] }
    override fun observePendingSyncCount(): Flow<Int> =
        notes.map { all -> all.values.count { it.syncStatus != SyncStatus.Synced } }

    override suspend fun upsert(note: Note): AppResult<Unit> {
        notes.value = notes.value + (note.id to note)
        return AppResult.Success(Unit)
    }

    override suspend fun delete(id: String): AppResult<Unit> {
        notes.value[id]?.let { deleted[id] = it }
        notes.value = notes.value - id
        return AppResult.Success(Unit)
    }

    override suspend fun restore(id: String): AppResult<Unit> {
        deleted.remove(id)?.let { notes.value = notes.value + (id to it) }
        return AppResult.Success(Unit)
    }

    override suspend fun sync(): AppResult<Unit> = AppResult.Success(Unit)

    fun current(): List<Note> = notes.value.values.toList()
}

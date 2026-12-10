package com.app.notesapp.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.app.notesapp.core.database.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE is_deleted = 0 ORDER BY is_pinned DESC, updated_at DESC")
    fun observeVisible(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id AND is_deleted = 0")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE sync_status != 'Synced'")
    suspend fun getPendingSync(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes WHERE sync_status != 'Synced'")
    fun observePendingSyncCount(): Flow<Int>

    @Upsert
    suspend fun upsert(note: NoteEntity)

    @Upsert
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("UPDATE notes SET is_deleted = 1, sync_status = 'PendingDelete', updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("UPDATE notes SET is_deleted = 0, sync_status = 'PendingUpload', updated_at = :updatedAt WHERE id = :id")
    suspend fun restore(id: String, updatedAt: Long)

    @Query("UPDATE notes SET sync_status = 'Synced' WHERE id = :id AND updated_at = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun hardDeleteAll(ids: List<String>)

    @Query("DELETE FROM notes")
    suspend fun clear()

    /**
     * The server kept a newer copy than the one we uploaded. Take it, unless the note was
     * edited again locally while the upload was in flight (that edit goes up next sync).
     */
    @Transaction
    suspend fun replaceIfUnchanged(serverCopy: NoteEntity, uploadedUpdatedAt: Long) {
        val current = getById(serverCopy.id) ?: return
        if (current.updatedAt == uploadedUpdatedAt && !current.isDeleted) upsert(serverCopy)
    }

    /**
     * Applies a server snapshot without overwriting local edits that are not uploaded yet
     * (offline-first rule: pending local changes win until they are pushed).
     */
    @Transaction
    suspend fun mergeRemote(remote: List<NoteEntity>, remoteDeletedIds: List<String>) {
        val pendingIds = getPendingSync().map { it.id }.toSet()
        upsertAll(remote.filterNot { it.id in pendingIds })
        hardDeleteAll(remoteDeletedIds.filterNot { it in pendingIds })
    }
}

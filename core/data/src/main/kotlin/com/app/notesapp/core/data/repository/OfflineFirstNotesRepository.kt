package com.app.notesapp.core.data.repository

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.common.Dispatcher
import com.app.notesapp.core.common.NotesDispatchers
import com.app.notesapp.core.data.mapper.asEntity
import com.app.notesapp.core.data.mapper.asNetworkModel
import com.app.notesapp.core.data.sync.SyncScheduler
import com.app.notesapp.core.database.dao.NoteDao
import com.app.notesapp.core.database.entity.NoteEntity
import com.app.notesapp.core.database.entity.asEntity
import com.app.notesapp.core.database.entity.asExternalModel
import com.app.notesapp.core.datastore.SessionStore
import com.app.notesapp.core.datastore.UserPreferencesDataSource
import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.network.NotesNetworkDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.app.notesapp.core.data.sync.SyncLock
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first:
 * - Reads always come from Room, so the UI works with no network and updates reactively.
 * - Writes go to Room first (marked Pending) and a background sync is requested.
 * - [sync] pushes pending changes, then pulls the server's delta since the last sync.
 */
@Singleton
internal class OfflineFirstNotesRepository @Inject constructor(
    private val noteDao: NoteDao,
    private val network: NotesNetworkDataSource,
    private val preferences: UserPreferencesDataSource,
    private val sessionStore: SessionStore,
    private val syncScheduler: SyncScheduler,
    private val syncLock: SyncLock,
    @Dispatcher(NotesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : NotesRepository {

    override fun observeNotes(): Flow<List<Note>> =
        noteDao.observeVisible().map { list -> list.map { it.asExternalModel() } }

    override fun observePendingSyncCount(): Flow<Int> = noteDao.observePendingSyncCount()

    override fun observeNote(id: String): Flow<Note?> =
        noteDao.observeById(id).map { it?.asExternalModel() }

    override suspend fun upsert(note: Note): AppResult<Unit> = localWrite {
        noteDao.upsert(note.asEntity())
    }

    override suspend fun delete(id: String): AppResult<Unit> = localWrite {
        noteDao.softDelete(id, Clock.System.now().toEpochMilliseconds())
    }

    override suspend fun restore(id: String): AppResult<Unit> = localWrite {
        noteDao.restore(id, Clock.System.now().toEpochMilliseconds())
    }

    override suspend fun sync(): AppResult<Unit> = withContext(ioDispatcher) {
        // One sync at a time (WorkManager and pull-to-refresh may overlap), and never
        // while sign-in or sign-out is clearing local data.
        syncLock.mutex.withLock {
            val pushResult = pushPendingChanges()
            if (pushResult.isUnauthorized()) return@withLock onSessionExpired()

            val pullResult = pullRemoteChanges()
            if (pullResult.isUnauthorized()) return@withLock onSessionExpired()

            // Report the first failure, but keep whatever succeeded.
            listOf(pushResult, pullResult).firstOrNull { it is AppResult.Failure } ?: AppResult.Success(Unit)
        }
    }

    private suspend fun pushPendingChanges(): AppResult<Unit> {
        var firstError: AppResult.Failure? = null
        for (entity in noteDao.getPendingSync()) {
            val result = if (entity.isDeleted) pushDelete(entity.id) else pushUpsert(entity)
            if (result is AppResult.Failure) {
                if (result.error is AppError.Unauthorized) return result
                firstError = firstError ?: result
            }
        }
        return firstError ?: AppResult.Success(Unit)
    }

    private suspend fun pushUpsert(entity: NoteEntity): AppResult<Unit> =
        when (val result = network.upsert(entity.asNetworkModel())) {
            is AppResult.Success -> {
                val serverCopy = result.data
                if (serverCopy.updatedAt > entity.updatedAt) {
                    // Last-write-wins on the server rejected our older edit and returned
                    // the newer copy. Keep that, or this device would hold the stale text
                    // forever (the delta pull has already moved past it).
                    noteDao.replaceIfUnchanged(serverCopy.asEntity(), uploadedUpdatedAt = entity.updatedAt)
                } else {
                    // Only marks Synced if the note wasn't edited again during the upload.
                    noteDao.markSynced(entity.id, entity.updatedAt)
                }
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> result
        }

    private suspend fun pushDelete(id: String): AppResult<Unit> {
        val result = network.delete(id)
        // NotFound means it is already gone on the server, which is what we wanted.
        val goneOnServer = result is AppResult.Success ||
            (result is AppResult.Failure && result.error is AppError.NotFound)
        if (!goneOnServer) return result
        noteDao.hardDelete(id)
        return AppResult.Success(Unit)
    }

    private suspend fun pullRemoteChanges(): AppResult<Unit> {
        val since = preferences.preferences.first().lastSyncedAt?.toEpochMilliseconds() ?: 0L
        return when (val result = network.getChanges(since)) {
            is AppResult.Success -> {
                val changes = result.data
                noteDao.mergeRemote(changes.notes.map { it.asEntity() }, changes.deletedIds)
                preferences.setLastSyncedAt(Instant.fromEpochMilliseconds(changes.serverTime))
                Timber.d("Pulled %d notes, %d deletions", changes.notes.size, changes.deletedIds.size)
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> result
        }
    }

    /**
     * Refresh token was rejected: clearing the session sends the user back to login.
     * Local notes are kept (they may hold unsynced edits) and tagged with their owner, so
     * signing in as a different account wipes them instead of mixing the two.
     */
    private suspend fun onSessionExpired(): AppResult<Unit> {
        Timber.w("Session expired during sync")
        sessionStore.current()?.let { preferences.setOwnerUserId(it.userId) }
        sessionStore.clear()
        return AppResult.Failure(AppError.Unauthorized)
    }

    private suspend fun localWrite(block: suspend () -> Unit): AppResult<Unit> =
        try {
            withContext(ioDispatcher) { block() }
            syncScheduler.requestSync()
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Local write failed")
            AppResult.Failure(AppError.Unknown(e))
        }

    private fun AppResult<*>.isUnauthorized() =
        this is AppResult.Failure && error is AppError.Unauthorized
}

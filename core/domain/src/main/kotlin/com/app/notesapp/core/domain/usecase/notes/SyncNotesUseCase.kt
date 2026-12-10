package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Manual sync (pull-to-refresh). Background sync runs the same repository call from WorkManager. */
class SyncNotesUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.sync()
}

/** How many local changes would be lost if the user signed out right now. */
class ObservePendingSyncCountUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    operator fun invoke(): Flow<Int> = repository.observePendingSyncCount()
}

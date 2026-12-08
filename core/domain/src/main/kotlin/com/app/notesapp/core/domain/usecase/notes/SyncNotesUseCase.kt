package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import javax.inject.Inject

/** Manual sync (pull-to-refresh). Background sync runs the same repository call from WorkManager. */
class SyncNotesUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.sync()
}

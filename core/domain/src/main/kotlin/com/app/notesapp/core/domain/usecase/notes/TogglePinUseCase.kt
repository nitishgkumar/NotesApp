package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.domain.util.TimeProvider
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.SyncStatus
import javax.inject.Inject

class TogglePinUseCase @Inject constructor(
    private val repository: NotesRepository,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(note: Note): AppResult<Unit> =
        repository.upsert(
            note.copy(
                isPinned = !note.isPinned,
                updatedAt = timeProvider.now(),
                syncStatus = SyncStatus.PendingUpload,
            ),
        )
}

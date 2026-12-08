package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import javax.inject.Inject

/** Soft delete: the note is hidden at once and removed on the server at the next sync. */
class DeleteNoteUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    suspend operator fun invoke(id: String): AppResult<Unit> = repository.delete(id)
}

/** Undo for [DeleteNoteUseCase], offered from the snackbar. */
class RestoreNoteUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    suspend operator fun invoke(id: String): AppResult<Unit> = repository.restore(id)
}

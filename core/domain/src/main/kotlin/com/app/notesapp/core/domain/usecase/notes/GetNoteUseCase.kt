package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.model.Note
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetNoteUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    operator fun invoke(id: String): Flow<Note?> = repository.observeNote(id)
}

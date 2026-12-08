package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.domain.util.IdGenerator
import com.app.notesapp.core.domain.util.TimeProvider
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.SyncStatus
import javax.inject.Inject

/** Creates a new note or updates an existing one. Returns the saved note's id. */
class SaveNoteUseCase @Inject constructor(
    private val repository: NotesRepository,
    private val timeProvider: TimeProvider,
    private val idGenerator: IdGenerator,
) {
    data class Params(
        val id: String?,
        val title: String,
        val content: String,
        val color: NoteColor,
        val tags: List<String>,
        val isPinned: Boolean,
    )

    suspend operator fun invoke(params: Params, existing: Note?): AppResult<String> {
        val title = params.title.trim()
        val content = params.content.trim()
        if (title.isEmpty() && content.isEmpty()) {
            return AppResult.Failure(AppError.Validation(field = FIELD_EMPTY_NOTE))
        }
        if (title.length > MAX_TITLE_LENGTH) {
            return AppResult.Failure(AppError.Validation(field = FIELD_TITLE_TOO_LONG))
        }

        val now = timeProvider.now()
        val note = Note(
            id = params.id ?: idGenerator.newId(),
            title = title,
            content = content,
            color = params.color,
            tags = normalizeTags(params.tags),
            isPinned = params.isPinned,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            syncStatus = SyncStatus.PendingUpload,
        )
        return when (val result = repository.upsert(note)) {
            is AppResult.Success -> AppResult.Success(note.id)
            is AppResult.Failure -> result
        }
    }

    private fun normalizeTags(tags: List<String>): List<String> =
        tags.map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TAGS)

    companion object {
        const val FIELD_EMPTY_NOTE = "empty_note"
        const val FIELD_TITLE_TOO_LONG = "title_too_long"
        const val MAX_TITLE_LENGTH = 120
        const val MAX_TAGS = 5
    }
}

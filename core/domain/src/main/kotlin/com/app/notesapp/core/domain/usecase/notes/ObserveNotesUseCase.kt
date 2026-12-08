package com.app.notesapp.core.domain.usecase.notes

import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Filtering, search and ordering are business rules, so they live here and not in the
 * ViewModel or the DAO. Pinned notes first, then most recently edited.
 */
class ObserveNotesUseCase @Inject constructor(
    private val repository: NotesRepository,
) {
    operator fun invoke(query: String, filter: NoteFilter): Flow<List<Note>> =
        repository.observeNotes().map { notes ->
            notes
                .filter { it.matches(filter) }
                .filter { it.matches(query.trim()) }
                .sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })
        }

    private fun Note.matches(filter: NoteFilter): Boolean = when (filter) {
        NoteFilter.All -> true
        NoteFilter.Pinned -> isPinned
        is NoteFilter.Tag -> tags.any { it.equals(filter.name, ignoreCase = true) }
    }

    private fun Note.matches(query: String): Boolean =
        query.isEmpty() ||
            title.contains(query, ignoreCase = true) ||
            content.contains(query, ignoreCase = true) ||
            tags.any { it.contains(query, ignoreCase = true) }
}

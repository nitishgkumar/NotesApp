package com.app.notesapp.feature.notes

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteFilter

/** Everything the screen draws, in one immutable object (single source of truth for the UI). */
data class NotesUiState(
    val isLoading: Boolean = true,
    val userName: String? = null,
    val query: String = "",
    val filter: NoteFilter = NoteFilter.All,
    val tags: List<String> = emptyList(),
    val pinned: List<Note> = emptyList(),
    val others: List<Note> = emptyList(),
    val totalCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val isRefreshing: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && pinned.isEmpty() && others.isEmpty()
    val isFiltering: Boolean get() = query.isNotBlank() || filter != NoteFilter.All
}

/** One-off events (shown once, not part of state, so they don't replay on rotation). */
sealed interface NotesEffect {
    data class NoteDeleted(val noteId: String) : NotesEffect
    data class Error(val error: AppError) : NotesEffect
}

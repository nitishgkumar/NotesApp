package com.app.notesapp.core.model

/** What the notes grid is currently showing. */
sealed interface NoteFilter {
    data object All : NoteFilter
    data object Pinned : NoteFilter
    data class Tag(val name: String) : NoteFilter
}

package com.app.notesapp.feature.editor

import com.app.notesapp.core.model.NoteColor

data class EditorUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val title: String = "",
    val content: String = "",
    val color: NoteColor = NoteColor.Default,
    val tags: List<String> = emptyList(),
    val tagInput: String = "",
    val isPinned: Boolean = false,
    val isSaving: Boolean = false,
)

sealed interface EditorEffect {
    data object Close : EditorEffect
    data class ShowMessage(val messageRes: Int, val arg: Int? = null) : EditorEffect
}

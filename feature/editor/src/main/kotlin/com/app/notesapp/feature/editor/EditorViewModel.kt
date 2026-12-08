package com.app.notesapp.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.domain.usecase.notes.DeleteNoteUseCase
import com.app.notesapp.core.domain.usecase.notes.GetNoteUseCase
import com.app.notesapp.core.domain.usecase.notes.SaveNoteUseCase
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.feature.editor.navigation.EditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val getNote: GetNoteUseCase,
    private val saveNote: SaveNoteUseCase,
    private val deleteNote: DeleteNoteUseCase,
) : ViewModel() {

    // Type-safe navigation argument, read straight from the back stack entry.
    private val noteId: String? = savedStateHandle.toRoute<EditorRoute>().noteId
    private var original: Note? = null

    private val _uiState = MutableStateFlow(EditorUiState(isNew = noteId == null))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val effectChannel = Channel<EditorEffect>(Channel.BUFFERED)
    val effects: Flow<EditorEffect> = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val note = noteId?.let { getNote(it).first() }
            original = note
            _uiState.value = EditorUiState(
                isLoading = false,
                isNew = note == null,
                // Text survives process death via SavedStateHandle; otherwise start from the note.
                title = savedStateHandle[KEY_TITLE] ?: note?.title.orEmpty(),
                content = savedStateHandle[KEY_CONTENT] ?: note?.content.orEmpty(),
                color = note?.color ?: NoteColor.Default,
                tags = note?.tags.orEmpty(),
                isPinned = note?.isPinned ?: false,
            )
        }
    }

    fun onTitleChange(value: String) {
        savedStateHandle[KEY_TITLE] = value
        _uiState.update { it.copy(title = value) }
    }

    fun onContentChange(value: String) {
        savedStateHandle[KEY_CONTENT] = value
        _uiState.update { it.copy(content = value) }
    }

    fun onColorChange(color: NoteColor) = _uiState.update { it.copy(color = color) }

    fun onTogglePin() = _uiState.update { it.copy(isPinned = !it.isPinned) }

    fun onTagInputChange(value: String) {
        // Space or comma finishes a tag, like most tag inputs.
        if (value.endsWith(' ') || value.endsWith(',')) {
            onAddTag(value.dropLast(1))
        } else {
            _uiState.update { it.copy(tagInput = value) }
        }
    }

    fun onAddTag(raw: String = _uiState.value.tagInput) {
        val tag = raw.trim().removePrefix("#").lowercase()
        _uiState.update { state ->
            if (tag.isEmpty() || tag in state.tags || state.tags.size >= SaveNoteUseCase.MAX_TAGS) {
                state.copy(tagInput = "")
            } else {
                state.copy(tags = state.tags + tag, tagInput = "")
            }
        }
    }

    fun onRemoveTag(tag: String) = _uiState.update { it.copy(tags = it.tags - tag) }

    /** Back = save. An untouched or empty new note is simply discarded. */
    fun onBack() {
        val state = _uiState.value
        val nothingToSave = state.isNew && state.title.isBlank() && state.content.isBlank()
        if (nothingToSave || !hasChanges(state)) {
            viewModelScope.launch { effectChannel.send(EditorEffect.Close) }
        } else {
            onSave()
        }
    }

    fun onSave() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val params = SaveNoteUseCase.Params(
                id = noteId,
                title = state.title,
                content = state.content,
                color = state.color,
                tags = state.tags + listOfNotNull(state.tagInput.takeIf { it.isNotBlank() }),
                isPinned = state.isPinned,
            )
            when (val result = saveNote(params, original)) {
                is AppResult.Success -> effectChannel.send(EditorEffect.Close)
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSaving = false) }
                    effectChannel.send(result.error.toMessage())
                }
            }
        }
    }

    fun onDelete() {
        val id = noteId ?: return
        viewModelScope.launch {
            deleteNote(id)
            effectChannel.send(EditorEffect.Close)
        }
    }

    private fun hasChanges(state: EditorUiState): Boolean {
        val note = original ?: return true
        return note.title != state.title.trim() ||
            note.content != state.content.trim() ||
            note.color != state.color ||
            note.tags != state.tags ||
            note.isPinned != state.isPinned ||
            state.tagInput.isNotBlank()
    }

    private fun AppError.toMessage(): EditorEffect.ShowMessage = when {
        this is AppError.Validation && field == SaveNoteUseCase.FIELD_EMPTY_NOTE ->
            EditorEffect.ShowMessage(R.string.editor_error_empty)
        this is AppError.Validation && field == SaveNoteUseCase.FIELD_TITLE_TOO_LONG ->
            EditorEffect.ShowMessage(R.string.editor_error_title_long, SaveNoteUseCase.MAX_TITLE_LENGTH)
        else -> EditorEffect.ShowMessage(R.string.editor_error_generic)
    }

    private companion object {
        const val KEY_TITLE = "editor_title"
        const val KEY_CONTENT = "editor_content"
    }
}

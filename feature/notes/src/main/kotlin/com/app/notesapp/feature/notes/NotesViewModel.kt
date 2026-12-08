package com.app.notesapp.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.common.onFailure
import com.app.notesapp.core.domain.usecase.auth.ObserveCurrentUserUseCase
import com.app.notesapp.core.domain.usecase.notes.DeleteNoteUseCase
import com.app.notesapp.core.domain.usecase.notes.ObserveNotesUseCase
import com.app.notesapp.core.domain.usecase.notes.ObserveTagsUseCase
import com.app.notesapp.core.domain.usecase.notes.RestoreNoteUseCase
import com.app.notesapp.core.domain.usecase.notes.SyncNotesUseCase
import com.app.notesapp.core.domain.usecase.notes.TogglePinUseCase
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteFilter
import com.app.notesapp.core.model.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Unidirectional data flow: the screen sends events (on... functions), the ViewModel
 * combines domain Flows + local UI inputs into one [NotesUiState], the screen renders it.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotesViewModel @Inject constructor(
    observeNotes: ObserveNotesUseCase,
    observeTags: ObserveTagsUseCase,
    observeCurrentUser: ObserveCurrentUserUseCase,
    private val togglePin: TogglePinUseCase,
    private val deleteNote: DeleteNoteUseCase,
    private val restoreNote: RestoreNoteUseCase,
    private val syncNotes: SyncNotesUseCase,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow<NoteFilter>(NoteFilter.All)
    private val isRefreshing = MutableStateFlow(false)

    private val effectChannel = Channel<NotesEffect>(Channel.BUFFERED)
    val effects: Flow<NotesEffect> = effectChannel.receiveAsFlow()

    // Debounce so the list isn't re-filtered on every keystroke; flatMapLatest cancels
    // the previous query's flow as soon as a new one arrives.
    private val visibleNotes: Flow<List<Note>> =
        combine(query.debounce(SEARCH_DEBOUNCE_MS), filter, ::Pair)
            .flatMapLatest { (q, f) -> observeNotes(q, f) }

    private val allNotes: Flow<List<Note>> = observeNotes(query = "", filter = NoteFilter.All)

    private val inputs = combine(query, filter, isRefreshing, ::Triple)

    val uiState: StateFlow<NotesUiState> = combine(
        visibleNotes,
        allNotes,
        observeTags(),
        observeCurrentUser(),
        inputs,
    ) { visible, all, tags, user, (q, f, refreshing) ->
        NotesUiState(
            isLoading = false,
            userName = user?.name?.substringBefore(' '),
            query = q,
            filter = f,
            tags = tags,
            pinned = visible.filter { it.isPinned },
            others = visible.filterNot { it.isPinned },
            totalCount = all.size,
            pendingSyncCount = all.count { it.syncStatus != SyncStatus.Synced },
            isRefreshing = refreshing,
        )
    }.stateIn(
        scope = viewModelScope,
        // Keeps the flow alive for 5 s after the UI stops (e.g. rotation) to avoid a reload.
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = NotesUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: NoteFilter) {
        filter.value = value
    }

    fun onTogglePin(note: Note) = viewModelScope.launch {
        togglePin(note).onFailure { effectChannel.send(NotesEffect.Error(it)) }
    }

    fun onDelete(note: Note) = viewModelScope.launch {
        when (val result = deleteNote(note.id)) {
            is AppResult.Success -> effectChannel.send(NotesEffect.NoteDeleted(note.id))
            is AppResult.Failure -> effectChannel.send(NotesEffect.Error(result.error))
        }
    }

    fun onUndoDelete(noteId: String) = viewModelScope.launch {
        restoreNote(noteId).onFailure { effectChannel.send(NotesEffect.Error(it)) }
    }

    fun onRefresh() = viewModelScope.launch {
        isRefreshing.value = true
        syncNotes().onFailure { effectChannel.send(NotesEffect.Error(it)) }
        isRefreshing.value = false
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

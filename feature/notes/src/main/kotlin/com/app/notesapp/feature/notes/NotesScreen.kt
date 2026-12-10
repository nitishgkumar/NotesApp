package com.app.notesapp.feature.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.designsystem.component.NotesEmptyState
import com.app.notesapp.core.designsystem.component.NotesLoading
import com.app.notesapp.core.designsystem.component.NotesSearchField
import com.app.notesapp.core.designsystem.component.NotesSectionHeader
import com.app.notesapp.core.designsystem.theme.NotesTheme
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.NoteFilter
import com.app.notesapp.core.model.SyncStatus
import com.app.notesapp.feature.notes.component.NoteCard
import kotlinx.datetime.Clock

/** Stateful entry point: owns the ViewModel and one-off effects (snackbars). */
@Composable
internal fun NotesScreenRoute(
    onAddNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: NotesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NotesEffect.NoteDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.notes_deleted),
                        actionLabel = context.getString(R.string.notes_undo),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete(effect.noteId)
                }
                is NotesEffect.Error -> snackbarHostState.showSnackbar(context.getString(effect.error.messageRes()))
            }
        }
    }

    NotesScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onRefresh = viewModel::onRefresh,
        onAddNote = onAddNote,
        onOpenNote = onOpenNote,
        onTogglePin = viewModel::onTogglePin,
        onDelete = viewModel::onDelete,
        onOpenSettings = onOpenSettings,
    )
}

/** Stateless: renders [state] and reports events. Previews and UI tests use this directly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotesScreen(
    state: NotesUiState,
    snackbarHostState: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (NoteFilter) -> Unit,
    onRefresh: () -> Unit,
    onAddNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyStaggeredGridState()
    val fabExpanded by remember { derivedStateOf { gridState.firstVisibleItemIndex == 0 } }

    Scaffold(
        modifier = modifier,
        topBar = {
            NotesHeader(
                state = state,
                onQueryChange = onQueryChange,
                onFilterChange = onFilterChange,
                onOpenSettings = onOpenSettings,
            )
        },
        floatingActionButton = {
            val newNoteLabel = stringResource(R.string.notes_new_note)
            ExtendedFloatingActionButton(
                onClick = onAddNote,
                // The animated label isn't exposed to accessibility services (TalkBack saw an
                // unlabeled button), and it disappears entirely when the FAB collapses.
                modifier = Modifier.semantics { contentDescription = newNoteLabel },
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.notes_new_note)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.isLoading -> NotesLoading()
                state.isEmpty && state.isFiltering -> NotesEmptyState(
                    title = stringResource(R.string.notes_no_results_title),
                    message = stringResource(R.string.notes_no_results_message),
                    icon = Icons.Outlined.SearchOff,
                )
                state.isEmpty -> NotesEmptyState(
                    title = stringResource(R.string.notes_empty_title),
                    message = stringResource(R.string.notes_empty_message),
                    icon = Icons.AutoMirrored.Outlined.StickyNote2,
                )
                else -> NotesGrid(
                    state = state,
                    gridState = gridState,
                    onOpenNote = onOpenNote,
                    onTogglePin = onTogglePin,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun NotesHeader(
    state: NotesUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (NoteFilter) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        Modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.userName?.let { stringResource(R.string.notes_greeting, it) }
                        ?: stringResource(R.string.notes_greeting_fallback),
                    style = MaterialTheme.typography.headlineSmall,
                )
                val subtitle = buildString {
                    append(pluralStringResource(R.plurals.notes_count, state.totalCount, state.totalCount))
                    if (state.pendingSyncCount > 0) {
                        append(" · ")
                        append(stringResource(R.string.notes_pending_sync, state.pendingSyncCount))
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.notes_settings))
            }
        }

        NotesSearchField(
            query = state.query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.notes_search_placeholder),
            clearContentDescription = stringResource(R.string.notes_search_clear),
            modifier = Modifier.padding(top = 12.dp),
        )

        FilterRow(
            tags = state.tags,
            selected = state.filter,
            onSelect = onFilterChange,
        )
    }
}

@Composable
private fun FilterRow(
    tags: List<String>,
    selected: NoteFilter,
    onSelect: (NoteFilter) -> Unit,
) {
    val filters = listOf(NoteFilter.All, NoteFilter.Pinned) + tags.map { NoteFilter.Tag(it) }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(filters, key = { it.toString() }) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(if (filter == selected) NoteFilter.All else filter) },
                label = {
                    Text(
                        when (filter) {
                            NoteFilter.All -> stringResource(R.string.notes_filter_all)
                            NoteFilter.Pinned -> stringResource(R.string.notes_filter_pinned)
                            is NoteFilter.Tag -> "#${filter.name}"
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun NotesGrid(
    state: NotesUiState,
    gridState: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    onOpenNote: (String) -> Unit,
    onTogglePin: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    LazyVerticalStaggeredGrid(
        state = gridState,
        // Adaptive: 2 columns on phones, more on tablets / landscape, with no extra code.
        columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalItemSpacing = 12.dp,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        val showHeaders = state.pinned.isNotEmpty() && state.others.isNotEmpty()

        if (showHeaders) {
            item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                NotesSectionHeader(stringResource(R.string.notes_section_pinned))
            }
        }
        items(state.pinned, key = { it.id }) { note ->
            NoteCard(
                note = note,
                onClick = { onOpenNote(note.id) },
                onTogglePin = { onTogglePin(note) },
                onDelete = { onDelete(note) },
                modifier = Modifier.animateItem(), // Smooth move when a note is pinned/unpinned.
            )
        }
        if (showHeaders) {
            item(key = "header_others", span = StaggeredGridItemSpan.FullLine) {
                NotesSectionHeader(stringResource(R.string.notes_section_others))
            }
        }
        items(state.others, key = { it.id }) { note ->
            NoteCard(
                note = note,
                onClick = { onOpenNote(note.id) },
                onTogglePin = { onTogglePin(note) },
                onDelete = { onDelete(note) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

private fun AppError.messageRes(): Int = when (this) {
    AppError.Network -> R.string.error_network
    is AppError.Server -> R.string.error_server
    AppError.Unauthorized -> R.string.error_unauthorized
    else -> R.string.error_generic
}

@Preview(showBackground = true)
@Composable
private fun NotesScreenPreview() {
    val now = Clock.System.now()
    fun note(id: String, title: String, color: NoteColor, pinned: Boolean = false) = Note(
        id, title, "Some content for $title", color, listOf("work"), pinned, now, now, SyncStatus.Synced,
    )
    NotesTheme {
        NotesScreen(
            state = NotesUiState(
                isLoading = false,
                userName = "Demo",
                tags = listOf("work", "personal"),
                pinned = listOf(note("1", "Welcome", NoteColor.Purple, pinned = true)),
                others = listOf(note("2", "Groceries", NoteColor.Green), note("3", "Book list", NoteColor.Yellow)),
                totalCount = 3,
            ),
            snackbarHostState = SnackbarHostState(),
            onQueryChange = {}, onFilterChange = {}, onRefresh = {}, onAddNote = {},
            onOpenNote = {}, onTogglePin = {}, onDelete = {}, onOpenSettings = {},
        )
    }
}

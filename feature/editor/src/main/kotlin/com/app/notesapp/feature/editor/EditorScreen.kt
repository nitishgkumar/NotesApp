package com.app.notesapp.feature.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.notesapp.core.designsystem.component.NotesLoading
import com.app.notesapp.core.designsystem.theme.NotesTheme
import com.app.notesapp.core.designsystem.theme.noteCardColor
import com.app.notesapp.core.designsystem.theme.noteSwatchColor
import com.app.notesapp.core.model.NoteColor

@Composable
internal fun EditorScreenRoute(
    onClose: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EditorEffect.Close -> onClose()
                is EditorEffect.ShowMessage -> snackbarHostState.showSnackbar(
                    if (effect.arg != null) context.getString(effect.messageRes, effect.arg) else context.getString(effect.messageRes),
                )
            }
        }
    }

    // System back gesture saves too, not only the toolbar arrow.
    BackHandler(onBack = viewModel::onBack)

    EditorScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = viewModel::onBack,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange,
        onColorChange = viewModel::onColorChange,
        onTogglePin = viewModel::onTogglePin,
        onTagInputChange = viewModel::onTagInputChange,
        onAddTag = { viewModel.onAddTag() },
        onRemoveTag = viewModel::onRemoveTag,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditorScreen(
    state: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onColorChange: (NoteColor) -> Unit,
    onTogglePin: () -> Unit,
    onTagInputChange: (String) -> Unit,
    onAddTag: () -> Unit,
    onRemoveTag: (String) -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val background by animateColorAsState(noteCardColor(state.color.ordinal), label = "editorBackground")

    Scaffold(
        containerColor = background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.editor_back))
                    }
                },
                actions = {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (state.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(if (state.isPinned) R.string.editor_unpin else R.string.editor_pin),
                        )
                    }
                    if (!state.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, stringResource(R.string.editor_delete))
                        }
                    }
                    IconButton(onClick = onSave, enabled = !state.isSaving) {
                        Icon(Icons.Filled.Check, stringResource(R.string.editor_save))
                    }
                },
            )
        },
        bottomBar = {
            ColorPicker(
                selected = state.color,
                onSelect = onColorChange,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
    ) { padding ->
        if (state.isLoading) {
            NotesLoading(Modifier.padding(padding))
            return@Scaffold
        }

        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
        ) {
            TextField(
                value = state.title,
                onValueChange = onTitleChange,
                placeholder = { Text(stringResource(R.string.editor_title_hint), style = MaterialTheme.typography.headlineSmall) },
                textStyle = MaterialTheme.typography.headlineSmall,
                colors = transparentFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                state.tags.forEach { tag ->
                    InputChip(
                        selected = false,
                        onClick = { onRemoveTag(tag) },
                        label = { Text("#$tag") },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.editor_remove_tag, tag),
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
                TextField(
                    value = state.tagInput,
                    onValueChange = onTagInputChange,
                    placeholder = { Text("#" + stringResource(R.string.editor_tag_hint)) },
                    singleLine = true,
                    colors = transparentFieldColors(),
                    textStyle = MaterialTheme.typography.labelLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddTag() }),
                    modifier = Modifier.widthIn(min = 120.dp, max = 200.dp),
                )
            }

            TextField(
                value = state.content,
                onValueChange = onContentChange,
                placeholder = { Text(stringResource(R.string.editor_content_hint)) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = transparentFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.editor_delete_title)) },
            text = { Text(stringResource(R.string.editor_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.editor_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.editor_cancel)) }
            },
        )
    }
}

@Composable
private fun ColorPicker(
    selected: NoteColor,
    onSelect: (NoteColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        NoteColor.entries.forEach { color ->
            val isSelected = color == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(noteSwatchColor(color.ordinal), CircleShape)
                    .border(
                        BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        CircleShape,
                    )
                    .clickable { onSelect(color) },
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = stringResource(R.string.editor_color, color.name),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)

@Preview
@Composable
private fun EditorScreenPreview() {
    NotesTheme {
        EditorScreen(
            state = EditorUiState(
                isLoading = false,
                isNew = false,
                title = "Sprint 24",
                content = "Migrate settings to Compose",
                color = NoteColor.Blue,
                tags = listOf("work"),
                isPinned = true,
            ),
            snackbarHostState = SnackbarHostState(),
            onBack = {}, onSave = {}, onDelete = {}, onTitleChange = {}, onContentChange = {},
            onColorChange = {}, onTogglePin = {}, onTagInputChange = {}, onAddTag = {}, onRemoveTag = {},
        )
    }
}

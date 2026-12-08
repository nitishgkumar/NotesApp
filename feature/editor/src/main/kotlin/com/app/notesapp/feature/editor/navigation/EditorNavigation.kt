package com.app.notesapp.feature.editor.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.app.notesapp.feature.editor.EditorScreenRoute
import kotlinx.serialization.Serializable

/** noteId == null means "create a new note". */
@Serializable
data class EditorRoute(val noteId: String? = null)

fun NavController.navigateToEditor(noteId: String? = null) = navigate(EditorRoute(noteId))

fun NavGraphBuilder.editorScreen(onClose: () -> Unit) {
    composable<EditorRoute> {
        EditorScreenRoute(onClose = onClose)
    }
}

package com.app.notesapp.feature.notes.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.app.notesapp.feature.notes.NotesScreenRoute
import kotlinx.serialization.Serializable

/** Type-safe route: arguments are checked at compile time, not parsed from strings. */
@Serializable
data object NotesRoute

/** Each feature exposes only its route + a NavGraphBuilder extension; screens stay internal. */
fun NavGraphBuilder.notesScreen(
    onAddNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    composable<NotesRoute> {
        NotesScreenRoute(onAddNote = onAddNote, onOpenNote = onOpenNote, onOpenSettings = onOpenSettings)
    }
}

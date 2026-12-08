package com.app.notesapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.app.notesapp.feature.auth.navigation.LoginRoute
import com.app.notesapp.feature.auth.navigation.loginScreen
import com.app.notesapp.feature.editor.navigation.editorScreen
import com.app.notesapp.feature.editor.navigation.navigateToEditor
import com.app.notesapp.feature.notes.navigation.NotesRoute
import com.app.notesapp.feature.notes.navigation.notesScreen
import com.app.notesapp.feature.settings.AppInfo
import com.app.notesapp.feature.settings.navigation.SettingsRoute
import com.app.notesapp.feature.settings.navigation.settingsScreen

/**
 * The app module is the only place that knows about every feature. Features never
 * navigate to each other directly; they expose callbacks and the app wires them here.
 */
@Composable
fun NotesNavHost(
    isLoggedIn: Boolean,
    appInfo: AppInfo,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // Chosen once; later sign-in/sign-out changes navigate instead of rebuilding the graph.
    val startDestination: Any = remember { if (isLoggedIn) NotesRoute else LoginRoute }

    // Sign-out (or an expired session) from anywhere sends the user back to Login
    // and clears the back stack, so Back can't return to private screens.
    LaunchedEffect(isLoggedIn) {
        val target: Any = if (isLoggedIn) NotesRoute else LoginRoute
        val onLogin = navController.currentDestination?.route?.contains("LoginRoute") == true
        if (isLoggedIn == onLogin) {
            navController.navigate(target) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        loginScreen(onLoggedIn = { /* handled by the isLoggedIn effect above */ })
        notesScreen(
            onAddNote = { navController.navigateToEditor() },
            onOpenNote = { id -> navController.navigateToEditor(id) },
            onOpenSettings = { navController.navigate(SettingsRoute) },
        )
        editorScreen(onClose = { navController.popBackStack() })
        settingsScreen(appInfo = appInfo, onBack = { navController.popBackStack() })
    }
}

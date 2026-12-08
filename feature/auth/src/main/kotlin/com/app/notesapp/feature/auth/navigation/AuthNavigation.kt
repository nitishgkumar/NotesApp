package com.app.notesapp.feature.auth.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.app.notesapp.feature.auth.LoginScreenRoute
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

fun NavGraphBuilder.loginScreen(onLoggedIn: () -> Unit) {
    composable<LoginRoute> {
        LoginScreenRoute(onLoggedIn = onLoggedIn)
    }
}

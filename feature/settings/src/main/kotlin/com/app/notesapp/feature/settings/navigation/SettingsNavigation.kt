package com.app.notesapp.feature.settings.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.app.notesapp.feature.settings.AppInfo
import com.app.notesapp.feature.settings.SettingsScreenRoute
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

fun NavGraphBuilder.settingsScreen(appInfo: AppInfo, onBack: () -> Unit) {
    composable<SettingsRoute> {
        SettingsScreenRoute(appInfo = appInfo, onBack = onBack)
    }
}

package com.app.notesapp.core.model

import kotlinx.datetime.Instant

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.System,
    val appLockEnabled: Boolean = false,
    val lastSyncedAt: Instant? = null,
)

enum class ThemeMode { System, Light, Dark }

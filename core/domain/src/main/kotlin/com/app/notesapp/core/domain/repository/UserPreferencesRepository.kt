package com.app.notesapp.core.domain.repository

import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAppLockEnabled(enabled: Boolean)
}

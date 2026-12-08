package com.app.notesapp.core.data.repository

import com.app.notesapp.core.datastore.UserPreferencesDataSource
import com.app.notesapp.core.domain.repository.UserPreferencesRepository
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

internal class DefaultUserPreferencesRepository @Inject constructor(
    private val dataSource: UserPreferencesDataSource,
) : UserPreferencesRepository {
    override fun observePreferences(): Flow<UserPreferences> = dataSource.preferences
    override suspend fun setThemeMode(mode: ThemeMode) = dataSource.setThemeMode(mode)
    override suspend fun setAppLockEnabled(enabled: Boolean) = dataSource.setAppLockEnabled(enabled)
}

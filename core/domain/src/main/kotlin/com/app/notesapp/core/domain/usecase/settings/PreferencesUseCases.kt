package com.app.notesapp.core.domain.usecase.settings

import com.app.notesapp.core.domain.repository.UserPreferencesRepository
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObservePreferencesUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    operator fun invoke(): Flow<UserPreferences> = repository.observePreferences()
}

class SetThemeModeUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    suspend operator fun invoke(mode: ThemeMode) = repository.setThemeMode(mode)
}

class SetAppLockUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean) = repository.setAppLockEnabled(enabled)
}

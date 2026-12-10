package com.app.notesapp.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.app.notesapp.core.model.ThemeMode
import com.app.notesapp.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataSource @Inject constructor(
    @PreferencesDataStore private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[THEME_MODE]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.System,
            appLockEnabled = prefs[APP_LOCK] ?: false,
            lastSyncedAt = prefs[LAST_SYNCED_AT]?.let(Instant::fromEpochMilliseconds),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[APP_LOCK] = enabled }
    }

    suspend fun setLastSyncedAt(instant: Instant) {
        dataStore.edit { it[LAST_SYNCED_AT] = instant.toEpochMilliseconds() }
    }

    /** Called on sign-out: the next user starts with a full sync. Theme and lock stay. */
    suspend fun resetSyncState() {
        dataStore.edit {
            it.remove(LAST_SYNCED_AT)
            it.remove(OWNER_USER_ID)
        }
    }

    /**
     * The user the local notes belong to. Kept after an expired session (unlike the
     * session itself), so the next sign-in can tell whether it is the same account.
     */
    suspend fun ownerUserId(): String? = dataStore.data.first()[OWNER_USER_ID]

    suspend fun setOwnerUserId(userId: String) {
        dataStore.edit { it[OWNER_USER_ID] = userId }
    }

    private companion object {
        val OWNER_USER_ID = stringPreferencesKey("owner_user_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    }
}

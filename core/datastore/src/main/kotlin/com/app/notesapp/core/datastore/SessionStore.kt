package com.app.notesapp.core.datastore

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.app.notesapp.core.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists the signed-in session. Tokens are encrypted with the Keystore-backed
 * [CryptoManager] before being written; profile fields are not secret and stay plain.
 */
@Singleton
class SessionStore @Inject constructor(
    @SessionDataStore private val dataStore: DataStore<Preferences>,
    private val cryptoManager: CryptoManager,
) {
    val session: Flow<AuthSession?> = dataStore.data.map { it.toSession() }

    suspend fun current(): AuthSession? = session.first()

    suspend fun save(session: AuthSession) {
        dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.NAME] = session.name
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.ACCESS_TOKEN] = encrypt(session.accessToken)
            prefs[Keys.REFRESH_TOKEN] = encrypt(session.refreshToken)
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochMillis
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String, expiresAtEpochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = encrypt(accessToken)
            prefs[Keys.REFRESH_TOKEN] = encrypt(refreshToken)
            prefs[Keys.EXPIRES_AT] = expiresAtEpochMillis
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private fun Preferences.toSession(): AuthSession? {
        val userId = this[Keys.USER_ID] ?: return null
        val access = this[Keys.ACCESS_TOKEN] ?: return null
        val refresh = this[Keys.REFRESH_TOKEN] ?: return null
        return runCatching {
            AuthSession(
                userId = userId,
                name = this[Keys.NAME].orEmpty(),
                email = this[Keys.EMAIL].orEmpty(),
                accessToken = decrypt(access),
                refreshToken = decrypt(refresh),
                expiresAtEpochMillis = this[Keys.EXPIRES_AT] ?: 0L,
            )
        }.getOrNull() // Undecryptable (e.g. Keystore key wiped) = treat as signed out.
    }

    private fun encrypt(value: String): String =
        Base64.encodeToString(cryptoManager.encrypt(value.encodeToByteArray()), Base64.NO_WRAP)

    private fun decrypt(value: String): String =
        cryptoManager.decrypt(Base64.decode(value, Base64.NO_WRAP)).decodeToString()

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val EXPIRES_AT = longPreferencesKey("expires_at")
    }
}

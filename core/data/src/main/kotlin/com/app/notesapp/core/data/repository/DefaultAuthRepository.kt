package com.app.notesapp.core.data.repository

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.data.sync.SyncScheduler
import com.app.notesapp.core.database.dao.NoteDao
import com.app.notesapp.core.datastore.AuthSession
import com.app.notesapp.core.datastore.SessionStore
import com.app.notesapp.core.datastore.UserPreferencesDataSource
import com.app.notesapp.core.domain.repository.AuthRepository
import com.app.notesapp.core.model.User
import com.app.notesapp.core.network.NotesNetworkDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultAuthRepository @Inject constructor(
    private val network: NotesNetworkDataSource,
    private val sessionStore: SessionStore,
    private val preferences: UserPreferencesDataSource,
    private val noteDao: NoteDao,
    private val syncScheduler: SyncScheduler,
) : AuthRepository {

    override fun observeCurrentUser(): Flow<User?> =
        sessionStore.session
            .map { session -> session?.let { User(id = it.userId, name = it.name, email = it.email) } }
            .distinctUntilChanged()

    override suspend fun login(email: String, password: String): AppResult<User> =
        when (val result = network.login(email, password)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val tokens = result.data
                val user = tokens.user ?: return AppResult.Failure(AppError.Unknown())
                sessionStore.save(
                    AuthSession(
                        userId = user.id,
                        name = user.name,
                        email = user.email,
                        accessToken = tokens.accessToken,
                        refreshToken = tokens.refreshToken,
                        expiresAtEpochMillis = System.currentTimeMillis() + tokens.expiresInSeconds * 1000,
                    ),
                )
                // First sync pulls the user's notes; the grid fills in as they arrive.
                syncScheduler.requestSync()
                syncScheduler.schedulePeriodicSync()
                AppResult.Success(User(id = user.id, name = user.name, email = user.email))
            }
        }

    override suspend fun logout() {
        syncScheduler.cancelAll()
        noteDao.clear()
        preferences.resetSyncState()
        sessionStore.clear()
    }
}

package com.app.notesapp.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import com.app.notesapp.core.data.repository.DefaultAuthRepository
import com.app.notesapp.core.data.repository.OfflineFirstNotesRepository
import com.app.notesapp.core.data.sync.SyncLock
import com.app.notesapp.core.data.sync.SyncScheduler
import com.app.notesapp.core.database.NotesDatabase
import com.app.notesapp.core.datastore.SessionStore
import com.app.notesapp.core.datastore.UserPreferencesDataSource
import com.app.notesapp.core.model.Note
import com.app.notesapp.core.model.NoteColor
import com.app.notesapp.core.model.SyncStatus
import com.app.notesapp.core.network.NotesNetworkDataSource
import com.app.notesapp.core.network.dto.NoteDto
import com.app.notesapp.core.network.dto.NotesChangesResponse
import com.app.notesapp.core.network.dto.TokenResponse
import com.app.notesapp.core.network.dto.UserDto
import com.app.notesapp.core.security.CryptoManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/**
 * Integration tests for the sync / account fixes, on a real device: real Room database,
 * real DataStore files, real repositories. Only the server and WorkManager are faked.
 */
@RunWith(AndroidJUnit4::class)
class SyncAndAccountSafetyTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val files = mutableListOf<File>()

    private lateinit var database: NotesDatabase
    private lateinit var network: FakeNetwork
    private lateinit var preferences: UserPreferencesDataSource
    private lateinit var sessionStore: SessionStore
    private lateinit var notes: OfflineFirstNotesRepository
    private lateinit var auth: DefaultAuthRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java).build()
        network = FakeNetwork()
        preferences = UserPreferencesDataSource(dataStore("prefs"))
        sessionStore = SessionStore(dataStore("session"), PassThroughCrypto)
        val scheduler = NoOpScheduler
        val lock = SyncLock()
        notes = OfflineFirstNotesRepository(
            noteDao = database.noteDao(),
            network = network,
            preferences = preferences,
            sessionStore = sessionStore,
            syncScheduler = scheduler,
            syncLock = lock,
            ioDispatcher = Dispatchers.IO,
        )
        auth = DefaultAuthRepository(network, sessionStore, preferences, database.noteDao(), scheduler, lock)
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
        files.forEach { it.delete() }
    }

    // Bug 1 -----------------------------------------------------------------------------

    @Test
    fun expiredSession_thenDifferentAccount_startsEmpty_andUploadsNothingOfTheOldUser() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        notes.upsert(note("alice-draft", updatedAt = 100))
        preferences.setLastSyncedAt(Instant.fromEpochMilliseconds(50_000))

        network.rejectAuth = true
        assertEquals(AppResult.Failure(AppError.Unauthorized), notes.sync())
        assertNull("session cleared on expiry", sessionStore.current())

        network.rejectAuth = false
        auth.login("bob@test.dev", PASSWORD)

        assertTrue("Bob must not see Alice's notes", notes.observeNotes().first().isEmpty())
        assertNull("Bob starts with a full sync", preferences.preferences.first().lastSyncedAt)

        notes.sync()
        assertTrue("Alice's draft must never reach Bob's account", network.uploaded.none { it.id == "alice-draft" })
    }

    @Test
    fun expiredSession_thenSameAccount_keepsUnsyncedNotes() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        notes.upsert(note("alice-draft", updatedAt = 100))

        network.rejectAuth = true
        notes.sync()
        network.rejectAuth = false
        auth.login("alice@test.dev", PASSWORD)

        val kept = notes.observeNotes().first().single()
        assertEquals("alice-draft", kept.id)
        assertEquals(SyncStatus.PendingUpload, kept.syncStatus)
    }

    // Bug 2 -----------------------------------------------------------------------------

    @Test
    fun serverKeepsNewerCopy_deviceAdoptsIt_insteadOfMarkingStaleTextSynced() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        notes.upsert(note("n1", title = "old local edit", updatedAt = 100))
        network.serverCopies["n1"] = dto("n1", title = "newer edit from another device", updatedAt = 200)

        notes.sync()

        val local = notes.observeNote("n1").first()!!
        assertEquals("newer edit from another device", local.title)
        assertEquals(SyncStatus.Synced, local.syncStatus)
    }

    @Test
    fun serverAcceptsUpload_noteIsMarkedSynced() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        notes.upsert(note("n1", title = "mine", updatedAt = 100))

        notes.sync()

        val local = notes.observeNote("n1").first()!!
        assertEquals("mine", local.title)
        assertEquals(SyncStatus.Synced, local.syncStatus)
    }

    // Bug 3 (data side) -----------------------------------------------------------------

    @Test
    fun pendingSyncCount_countsUnsyncedChanges() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        notes.upsert(note("a", updatedAt = 1))
        notes.upsert(note("b", updatedAt = 2))
        assertEquals(2, notes.observePendingSyncCount().first())

        notes.sync()
        assertEquals(0, notes.observePendingSyncCount().first())
    }

    // Bug 4 -----------------------------------------------------------------------------

    @Test
    fun logoutDuringRunningSync_waitsForIt_andNothingIsWrittenBack() = runBlocking {
        auth.login("alice@test.dev", PASSWORD)
        network.remoteNotes += dto("server-note", title = "from server", updatedAt = 10)
        val pullGate = CompletableDeferred<Unit>()
        network.pullGate = pullGate

        val sync = scope.async { notes.sync() }
        network.pullStarted.await() // sync is now inside the lock, waiting on the server

        val logout = scope.async { auth.logout() }
        delay(300)
        assertTrue("logout must wait for the running sync", logout.isActive)

        pullGate.complete(Unit) // server answers; sync writes its notes, then logout runs
        sync.await()
        logout.await()

        assertTrue("no notes after sign-out", database.noteDao().getPendingSync().isEmpty())
        assertTrue("no notes after sign-out", notes.observeNotes().first().isEmpty())
        assertNull("sync state reset", preferences.preferences.first().lastSyncedAt)
        assertNull(sessionStore.current())
    }

    // Helpers ---------------------------------------------------------------------------

    private fun dataStore(name: String) = PreferenceDataStoreFactory.create(scope = scope) {
        File(context.cacheDir, "test_${name}_${UUID.randomUUID()}.preferences_pb").also { files += it }
    }

    private fun note(id: String, title: String = "Title $id", updatedAt: Long) = Note(
        id = id,
        title = title,
        content = "",
        color = NoteColor.Default,
        tags = emptyList(),
        isPinned = false,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(updatedAt),
        syncStatus = SyncStatus.PendingUpload,
    )

    private fun dto(id: String, title: String = "Title $id", updatedAt: Long) =
        NoteDto(id = id, title = title, content = "", color = "Default", createdAt = 0, updatedAt = updatedAt)

    private object PassThroughCrypto : CryptoManager {
        override fun encrypt(plain: ByteArray) = plain
        override fun decrypt(encrypted: ByteArray) = encrypted
    }

    private object NoOpScheduler : SyncScheduler {
        override fun requestSync() = Unit
        override fun schedulePeriodicSync() = Unit
        override fun cancelAll() = Unit
    }

    /** Last-write-wins server, like the app's mock backend. Users are keyed by email. */
    private class FakeNetwork : NotesNetworkDataSource {
        var rejectAuth = false
        val serverCopies = mutableMapOf<String, NoteDto>()
        val remoteNotes = mutableListOf<NoteDto>()
        val uploaded = mutableListOf<NoteDto>()
        var pullGate: CompletableDeferred<Unit>? = null
        val pullStarted = CompletableDeferred<Unit>()

        override suspend fun login(email: String, password: String): AppResult<TokenResponse> =
            AppResult.Success(
                TokenResponse(
                    accessToken = "access-$email",
                    refreshToken = "refresh-$email",
                    expiresInSeconds = 3600,
                    user = UserDto(id = "id-$email", name = email.substringBefore('@'), email = email),
                ),
            )

        override suspend fun getChanges(sinceEpochMillis: Long): AppResult<NotesChangesResponse> {
            if (rejectAuth) return AppResult.Failure(AppError.Unauthorized)
            pullStarted.complete(Unit)
            pullGate?.await()
            return AppResult.Success(NotesChangesResponse(remoteNotes.toList(), emptyList(), serverTime = 1_000_000))
        }

        override suspend fun upsert(note: NoteDto): AppResult<NoteDto> {
            if (rejectAuth) return AppResult.Failure(AppError.Unauthorized)
            uploaded += note
            val existing = serverCopies[note.id]
            if (existing != null && existing.updatedAt > note.updatedAt) return AppResult.Success(existing)
            serverCopies[note.id] = note
            return AppResult.Success(note)
        }

        override suspend fun delete(id: String): AppResult<Unit> =
            if (rejectAuth) AppResult.Failure(AppError.Unauthorized) else AppResult.Success(Unit)
    }

    private companion object {
        const val PASSWORD = "secret123"
    }
}

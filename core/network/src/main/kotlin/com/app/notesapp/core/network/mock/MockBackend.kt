package com.app.notesapp.core.network.mock

import android.content.Context
import com.app.notesapp.core.network.dto.NoteDto
import com.app.notesapp.core.network.dto.UserDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A tiny fake server. It keeps its own copy of the notes (separate from the app's database),
 * persisted to a file so that "server" data survives app restarts, just like a real backend.
 * First run is seeded from assets/mock/seed_notes.json.
 */
@Singleton
internal class MockBackend @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    @Serializable
    private data class ServerState(
        val notes: Map<String, NoteDto> = emptyMap(),
        val tombstones: Map<String, Long> = emptyMap(), // id -> deletedAt
    )

    private val file get() = File(context.noBackupFilesDir, "mock_server_state.json")
    private var state: ServerState? = null

    val demoUser = UserDto(id = "user-001", name = "Demo User", email = DEMO_EMAIL)

    fun checkCredentials(email: String, password: String): Boolean =
        email.equals(DEMO_EMAIL, ignoreCase = true) && password == DEMO_PASSWORD

    fun issueAccessToken(): Pair<String, Long> {
        val expiresAt = System.currentTimeMillis() + ACCESS_TOKEN_TTL_SECONDS * 1000
        return "mock-access.${UUID.randomUUID()}.$expiresAt" to ACCESS_TOKEN_TTL_SECONDS
    }

    fun issueRefreshToken(): String = "mock-refresh.${UUID.randomUUID()}"

    fun isAccessTokenValid(token: String?): Boolean {
        val expiresAt = token?.removePrefix("Bearer ")?.split('.')?.getOrNull(2)?.toLongOrNull() ?: return false
        return expiresAt > System.currentTimeMillis()
    }

    fun isRefreshTokenValid(token: String): Boolean = token.startsWith("mock-refresh.")

    @Synchronized
    fun changesSince(since: Long): Pair<List<NoteDto>, List<String>> {
        val s = load()
        return s.notes.values.filter { it.updatedAt > since } to
            s.tombstones.filter { it.value > since }.keys.toList()
    }

    /** Last-write-wins: an older update never overwrites a newer server copy. */
    @Synchronized
    fun upsert(note: NoteDto): NoteDto {
        val s = load()
        val existing = s.notes[note.id]
        if (existing != null && existing.updatedAt > note.updatedAt) return existing
        save(s.copy(notes = s.notes + (note.id to note), tombstones = s.tombstones - note.id))
        return note
    }

    @Synchronized
    fun delete(id: String) {
        val s = load()
        save(s.copy(notes = s.notes - id, tombstones = s.tombstones + (id to System.currentTimeMillis())))
    }

    private fun load(): ServerState = state ?: run {
        val loaded = if (file.exists()) {
            runCatching { json.decodeFromString<ServerState>(file.readText()) }.getOrNull()
        } else {
            null
        } ?: seed()
        loaded.also { state = it }
    }

    private fun save(newState: ServerState) {
        state = newState
        file.writeText(json.encodeToString(ServerState.serializer(), newState))
    }

    private fun seed(): ServerState {
        val raw = context.assets.open("mock/seed_notes.json").bufferedReader().use { it.readText() }
        val now = System.currentTimeMillis()
        // Seed timestamps are "minutes ago" offsets so the demo always looks recent.
        val notes = json.decodeFromString<List<NoteDto>>(raw).map { dto ->
            dto.copy(createdAt = now - dto.createdAt * 60_000, updatedAt = now - dto.updatedAt * 60_000)
        }
        return ServerState(notes = notes.associateBy { it.id }).also { save(it) }
    }

    companion object {
        const val DEMO_EMAIL = "demo@notesapp.dev"
        const val DEMO_PASSWORD = "Demo@123"
        // Short on purpose so the token refresh flow is visible in Logcat during a demo.
        private const val ACCESS_TOKEN_TTL_SECONDS = 120L
    }
}

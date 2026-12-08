package com.app.notesapp.core.model

import kotlinx.datetime.Instant

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val color: NoteColor,
    val tags: List<String>,
    val isPinned: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val syncStatus: SyncStatus,
)

enum class NoteColor { Default, Yellow, Green, Blue, Pink, Purple }

/** Offline-first: every local change is marked Pending until the server confirms it. */
enum class SyncStatus { Synced, PendingUpload, PendingDelete }

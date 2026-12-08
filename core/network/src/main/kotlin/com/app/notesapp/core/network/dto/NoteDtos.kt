package com.app.notesapp.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class NoteDto(
    val id: String,
    val title: String,
    val content: String,
    val color: String,
    val tags: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Delta response: everything changed since the client's last sync. */
@Serializable
data class NotesChangesResponse(
    val notes: List<NoteDto>,
    val deletedIds: List<String>,
    val serverTime: Long,
)

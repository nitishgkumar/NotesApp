package com.app.notesapp.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Database row. Kept separate from the domain [com.app.notesapp.core.model.Note] so the
 * schema can change (columns, indices) without touching business code.
 */
@Entity(
    tableName = "notes",
    indices = [Index("is_deleted"), Index("sync_status")],
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val color: String,
    val tags: List<String>,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "sync_status") val syncStatus: String,
    // Soft delete: hidden from the UI, kept until the server confirms the delete.
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)

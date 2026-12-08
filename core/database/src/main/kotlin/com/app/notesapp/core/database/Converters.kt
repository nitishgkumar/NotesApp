package com.app.notesapp.core.database

import androidx.room.TypeConverter

internal class Converters {
    @TypeConverter
    fun tagsToString(tags: List<String>): String = tags.joinToString(SEPARATOR)

    @TypeConverter
    fun stringToTags(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        // ASCII "unit separator": cannot appear in user-typed tags.
        const val SEPARATOR = "\u001F"
    }
}

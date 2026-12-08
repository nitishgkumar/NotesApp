package com.app.notesapp.core.database.di

import android.content.Context
import androidx.room.Room
import com.app.notesapp.core.database.DatabasePassphraseProvider
import com.app.notesapp.core.database.NotesDatabase
import com.app.notesapp.core.database.dao.NoteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    private const val DATABASE_NAME = "notes.db"

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        passphraseProvider: DatabasePassphraseProvider,
    ): NotesDatabase {
        System.loadLibrary("sqlcipher")
        return Room.databaseBuilder(context, NotesDatabase::class.java, DATABASE_NAME)
            // Every page of the database file is AES-256 encrypted by SQLCipher.
            .openHelperFactory(SupportOpenHelperFactory(rawKey(passphraseProvider.getPassphrase())))
            .build()
    }

    /**
     * Our key is already 32 random bytes, so it is passed as a raw key (x'hex').
     * A plain passphrase would make SQLCipher run PBKDF2 (256k iterations) on every
     * connection, which only helps with weak human passwords and costs seconds per open.
     */
    private fun rawKey(key: ByteArray): ByteArray =
        ("x'" + key.joinToString("") { "%02x".format(it) } + "'").toByteArray()

    @Provides
    fun provideNoteDao(database: NotesDatabase): NoteDao = database.noteDao()
}

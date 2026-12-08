package com.app.notesapp.core.data.di

import com.app.notesapp.core.data.repository.DefaultAuthRepository
import com.app.notesapp.core.data.repository.DefaultUserPreferencesRepository
import com.app.notesapp.core.data.repository.OfflineFirstNotesRepository
import com.app.notesapp.core.data.sync.SyncScheduler
import com.app.notesapp.core.data.sync.WorkManagerSyncScheduler
import com.app.notesapp.core.data.util.SystemTimeProvider
import com.app.notesapp.core.data.util.UuidGenerator
import com.app.notesapp.core.domain.repository.AuthRepository
import com.app.notesapp.core.domain.repository.NotesRepository
import com.app.notesapp.core.domain.repository.UserPreferencesRepository
import com.app.notesapp.core.domain.util.IdGenerator
import com.app.notesapp.core.domain.util.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds domain interfaces to data implementations. The only place they meet. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds abstract fun bindNotesRepository(impl: OfflineFirstNotesRepository): NotesRepository
    @Binds abstract fun bindAuthRepository(impl: DefaultAuthRepository): AuthRepository
    @Binds abstract fun bindPreferencesRepository(impl: DefaultUserPreferencesRepository): UserPreferencesRepository
    @Binds abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler
    @Binds abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
    @Binds abstract fun bindIdGenerator(impl: UuidGenerator): IdGenerator
}

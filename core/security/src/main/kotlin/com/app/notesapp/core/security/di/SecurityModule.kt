package com.app.notesapp.core.security.di

import com.app.notesapp.core.security.CryptoManager
import com.app.notesapp.core.security.KeystoreCryptoManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SecurityModule {
    @Binds
    abstract fun bindCryptoManager(impl: KeystoreCryptoManager): CryptoManager
}

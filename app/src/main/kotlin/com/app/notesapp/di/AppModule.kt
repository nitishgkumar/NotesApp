package com.app.notesapp.di

import com.app.notesapp.BuildConfig
import com.app.notesapp.core.network.NetworkConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /** The flavor (mock/prod) decides these values; library modules just consume them. */
    @Provides
    @Singleton
    fun provideNetworkConfig(): NetworkConfig = object : NetworkConfig {
        override val baseUrl: String = BuildConfig.BASE_URL
        override val useMockBackend: Boolean = BuildConfig.USE_MOCK_BACKEND
        override val enableHttpLogging: Boolean = BuildConfig.DEBUG
    }
}

package com.app.notesapp.core.network.di

import com.app.notesapp.core.network.NetworkConfig
import com.app.notesapp.core.network.NotesNetworkDataSource
import com.app.notesapp.core.network.RetrofitNotesNetworkDataSource
import com.app.notesapp.core.network.api.AuthApi
import com.app.notesapp.core.network.api.NotesApi
import com.app.notesapp.core.network.interceptor.AuthInterceptor
import com.app.notesapp.core.network.mock.MockInterceptor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.CertificatePinner
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class AuthenticatedClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class PublicClient

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NetworkBindsModule {
    @Binds
    abstract fun bindNetworkDataSource(impl: RetrofitNotesNetworkDataSource): NotesNetworkDataSource
}

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true // New server fields must not crash old app versions.
        explicitNulls = false
    }

    /** Base client shared by both: timeouts, logging, pinning and the mock server. */
    private fun baseClient(config: NetworkConfig): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .apply {
            if (!config.useMockBackend) {
                // Pins for the production host. Placeholder values: replace with the real
                // SPKI hashes (current + backup key) before pointing at a live server.
                certificatePinner(
                    CertificatePinner.Builder()
                        .add("api.notesapp.example.com", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
                        .add("api.notesapp.example.com", "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=")
                        .build(),
                )
            }
        }

    private fun OkHttpClient.Builder.addLoggingAndMock(
        config: NetworkConfig,
        mockInterceptor: Provider<MockInterceptor>,
    ): OkHttpClient.Builder = apply {
        if (config.enableHttpLogging) {
            addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                    redactHeader("Authorization") // Tokens never reach Logcat.
                },
            )
        }
        // Must be last: it plays the server and ends the chain.
        if (config.useMockBackend) addInterceptor(mockInterceptor.get())
    }

    @Provides
    @Singleton
    @PublicClient
    fun providePublicClient(
        config: NetworkConfig,
        mockInterceptor: Provider<MockInterceptor>,
    ): OkHttpClient = baseClient(config)
        .addLoggingAndMock(config, mockInterceptor)
        .build()

    @Provides
    @Singleton
    @AuthenticatedClient
    fun provideAuthenticatedClient(
        config: NetworkConfig,
        authInterceptor: AuthInterceptor,
        mockInterceptor: Provider<MockInterceptor>,
    ): OkHttpClient = baseClient(config)
        .addInterceptor(authInterceptor)
        .addLoggingAndMock(config, mockInterceptor)
        .build()

    private fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideAuthApi(config: NetworkConfig, @PublicClient client: OkHttpClient, json: Json): AuthApi =
        retrofit(config.baseUrl, client, json).create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideNotesApi(config: NetworkConfig, @AuthenticatedClient client: OkHttpClient, json: Json): NotesApi =
        retrofit(config.baseUrl, client, json).create(NotesApi::class.java)
}

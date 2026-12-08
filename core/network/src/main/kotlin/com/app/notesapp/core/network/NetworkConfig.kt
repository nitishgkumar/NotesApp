package com.app.notesapp.core.network

/**
 * Supplied by the app module from BuildConfig, so this library has no idea which flavor
 * (mock / prod) it is running in. Only the values differ.
 */
interface NetworkConfig {
    val baseUrl: String
    val useMockBackend: Boolean
    val enableHttpLogging: Boolean

    /** Fraction (0.0-1.0) of mock note requests that fail with 503, to exercise retry/error UI. */
    val mockFailureRate: Double get() = 0.1
}

package com.app.notesapp.core.network

import com.app.notesapp.core.common.AppError
import com.app.notesapp.core.common.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import timber.log.Timber
import java.io.IOException

/** Converts any Retrofit/OkHttp failure into an [AppError]. Exceptions stop here. */
suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T> =
    try {
        AppResult.Success(block())
    } catch (e: CancellationException) {
        throw e // Never swallow cancellation, or structured concurrency breaks.
    } catch (e: HttpException) {
        Timber.w(e, "HTTP %d", e.code())
        AppResult.Failure(
            when (e.code()) {
                401 -> AppError.Unauthorized
                404 -> AppError.NotFound
                else -> AppError.Server(e.code())
            },
        )
    } catch (e: IOException) {
        Timber.w(e, "Network error")
        AppResult.Failure(AppError.Network)
    } catch (e: SerializationException) {
        Timber.e(e, "Malformed response")
        AppResult.Failure(AppError.Unknown(e))
    }

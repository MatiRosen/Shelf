package com.rosenlabs.shelf.core.network

import com.rosenlabs.shelf.core.domain.DataError
import com.rosenlabs.shelf.core.domain.DataResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Runs a network [call] on [dispatcher] and maps its failures to a [DataError] at the data boundary (CLAUDE.md
 * rule 11). Starting a call can build the HTTP client (see [buildRetrofit]), so it never runs on the caller's thread.
 *
 * No connection or a timeout is [DataError.NO_CONNECTION]. An HTTP error, or a body the app cannot read (such as the
 * empty body FakeStore sends for a missing id), is [DataError.UNEXPECTED]. Cancellation is rethrown, never mapped.
 */
@Suppress("SwallowedException") // Each failure becomes a DataError: no caller needs the cause.
suspend fun <T> networkResult(dispatcher: CoroutineDispatcher, call: suspend () -> T): DataResult<T> =
    try {
        DataResult.Success(withContext(dispatcher) { call() })
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (noConnection: IOException) {
        DataResult.Failure(DataError.NO_CONNECTION)
    } catch (httpError: HttpException) {
        DataResult.Failure(DataError.UNEXPECTED)
    } catch (unreadable: SerializationException) {
        DataResult.Failure(DataError.UNEXPECTED)
    }

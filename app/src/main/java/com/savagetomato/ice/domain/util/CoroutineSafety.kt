package com.savagetomato.ice.domain.util

import kotlinx.coroutines.CancellationException

/**
 * Cancellation-safe replacement for [runCatching] around suspend calls:
 * always rethrows [CancellationException] to preserve structured concurrency.
 */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (error: Exception) {
        Result.failure(error)
    }

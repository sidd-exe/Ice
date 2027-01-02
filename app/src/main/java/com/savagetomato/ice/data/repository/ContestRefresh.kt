package com.savagetomato.ice.data.repository

import com.savagetomato.ice.domain.util.runSuspendCatching
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ContestRefresh(
    private val ttlMillis: Long,
    private val lastSuccess: suspend () -> Long?,
    private val saveSuccess: suspend (Long?) -> Unit
) {
    private val mutex = Mutex()

    // Read freshness after waiting for any in-flight replacement. A partial result
    // is useful to the caller but must remain eligible for another attempt.
    suspend fun run(force: Boolean, refreshBoth: suspend () -> Boolean): Result<Unit> =
        mutex.withLock {
            runSuspendCatching {
                val last = lastSuccess()
                if (force || last == null || System.currentTimeMillis() - last !in 0 until ttlMillis) {
                    saveSuccess(if (refreshBoth()) System.currentTimeMillis() else null)
                }
            }
        }
}

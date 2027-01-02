package com.savagetomato.ice

import com.savagetomato.ice.data.repository.ContestRefresh
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ContestRefreshTest {
    @Test fun waitingRefreshRechecksFreshnessAndPartialResultsRetry() = runBlocking {
        var saved: Long? = null
        val gate = ContestRefresh(60_000, { saved }, { saved = it })
        val release = CompletableDeferred<Unit>()
        val first = async(start = CoroutineStart.UNDISPATCHED) {
            gate.run(false) { release.await(); true }
        }
        val waiting = async(start = CoroutineStart.UNDISPATCHED) {
            gate.run(false) { error("Reused data should be fresh") }
        }
        assertFalse(waiting.isCompleted)
        release.complete(Unit)
        first.await().getOrThrow()
        waiting.await().getOrThrow()
        assertNotNull(saved)
        gate.run(true) { false }.getOrThrow()
        assertNull(saved)
        gate.run(false) { true }.getOrThrow()
        assertNotNull(saved)
    }
}

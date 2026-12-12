package com.savagetomato.ice

import com.savagetomato.ice.data.remote.CfResponse
import com.savagetomato.ice.data.remote.requireResult
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.shouldRetryWork
import java.io.IOException
import kotlinx.coroutines.CancellationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class BackgroundFailureTest {
    @Test
    fun cancelledJobsAndFatalErrorsEscapeResultHandling() {
        assertThrows(CancellationException::class.java) {
            runSuspendCatching<Unit> { throw CancellationException("work cancelled") }
        }
        assertThrows(AssertionError::class.java) {
            runSuspendCatching<Unit> { throw AssertionError("invariant violated") }
        }
    }

    @Test
    fun onlySuccessfulResponsesCanReplaceHistory() {
        val empty = CfResponse("OK", result = emptyList<Int>())
        assertEquals(emptyList<Int>(), empty.requireResult("ratings"))
        assertThrows(IllegalStateException::class.java) {
            empty.copy(status = "FAILED").requireResult("ratings")
        }
        assertThrows(IllegalStateException::class.java) {
            empty.copy(result = null).requireResult("ratings")
        }
        val rateLimit = assertThrows(IOException::class.java) {
            empty.copy(status = "FAILED", comment = "Call limit exceeded").requireResult("ratings")
        }
        assertTrue(shouldRetryWork(rateLimit, 0))
    }

    @Test
    fun transientErrorsRetryWithinBudgetAndPermanentErrorsStop() {
        fun http(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
        assertTrue(shouldRetryWork(http(429), 0))
        assertTrue(shouldRetryWork(http(503), 1))
        assertTrue(shouldRetryWork(IOException(), 1))
        assertFalse(shouldRetryWork(IOException(), 2))
        assertFalse(shouldRetryWork(http(404), 0))
        assertFalse(shouldRetryWork(SecurityException(), 0))
    }
}

package com.savagetomato.ice

import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.data.repository.fetchAtCoderHistory
import com.savagetomato.ice.ui.practice.training.ReactiveDateController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AuditPhase1FixesTest {

    @Test
    fun contestHistoryContinuesBeyondTenThousandWithOverlappingPages() = runBlocking {
        val solves = fetchAtCoderHistory() { from ->
            (from.coerceAtLeast(1)..minOf(from.coerceAtLeast(1) + 499, 10001)).map {
                KenkooooSubmissionDto(it, it, "p$it", "abc", "AC")
            }
        }
        assertEquals(10001, solves.solved.size)
    }

    @Test(expected = IllegalStateException::class)
    fun stalledHistoryCannotReplaceTheCache() {
        runBlocking {
            fetchAtCoderHistory() {
                List(500) { KenkooooSubmissionDto(it.toLong(), 2, "a", "abc", "AC") }
            }
        }
    }

    @Test
    fun reactiveDateControllerDetectsMidnightRollover() {
        var fakeToday = LocalDate.of(2026, 12, 9)
        val controller = ReactiveDateController { fakeToday }
        assertEquals("2026-12-09", controller.currentDate)
        assertFalse(controller.refresh())

        fakeToday = LocalDate.of(2026, 12, 10)
        assertTrue(controller.refresh())
        assertEquals("2026-12-10", controller.currentDateFlow.value)
    }

    @Test(expected = CancellationException::class)
    fun runSuspendCatchingRethrowsCancellationException() = runBlocking {
        runSuspendCatching<Unit> {
            throw CancellationException("job cancelled")
        }
        Unit
    }

    @Test
    fun runSuspendCatchingCapturesRegularException() = runBlocking {
        val result = runSuspendCatching<Unit> {
            throw IllegalStateException("network failure")
        }
        assertTrue(result.isFailure)
        assertEquals("network failure", result.exceptionOrNull()?.message)
    }

}

package com.savagetomato.ice

import com.savagetomato.ice.data.remote.CfPartyDto
import com.savagetomato.ice.data.remote.CfProblemDto
import com.savagetomato.ice.data.remote.CfSubmissionDto
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.ui.practice.training.PracticeTrainingViewModel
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
    fun fetchRecentAcSolvedIdsStopsImmediatelyWhenBatchSmallerThan500() = runBlocking {
        var calls = 0
        val solved = PracticeTrainingViewModel.fetchRecentAcSolvedIdsFromBatches(
            fetchBatch = {
                calls++
                listOf(
                    KenkooooSubmissionDto(1L, 1_700_000_010L, "abc350_a", "abc350", "AC"),
                    KenkooooSubmissionDto(2L, 1_700_000_020L, "abc350_b", "abc350", "WA")
                )
            },
            nowEpochSeconds = 1_700_000_100L
        )
        assertEquals(1, calls)
        assertEquals(setOf("ac_abc350_a"), solved)
    }

    @Test
    fun fetchRecentAcSolvedIdsStopsWhenNextBatchIsEmpty() = runBlocking {
        val requestedStarts = mutableListOf<Long>()
        val page1 = (0 until 500).map { i ->
            KenkooooSubmissionDto(
                id = i.toLong(),
                epochSecond = 1_700_000_000L + i,
                problemId = "abc350_a",
                contestId = "abc350",
                result = if (i == 499) "AC" else "WA"
            )
        }
        val solved = PracticeTrainingViewModel.fetchRecentAcSolvedIdsFromBatches(
            fetchBatch = { fromSec ->
                requestedStarts += fromSec
                if (requestedStarts.size == 1) page1 else emptyList()
            },
            nowEpochSeconds = 1_700_001_000L
        )
        assertEquals(2, requestedStarts.size)
        assertEquals(1_700_000_500L, requestedStarts[1])
        assertEquals(setOf("ac_abc350_a"), solved)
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

    @Test
    fun extractCodeforcesParticipatedContestIdsIncludesContestantAndOutOfCompOnly() {
        val submissions = listOf(
            CfSubmissionDto(
                id = 1L,
                contestId = 1950,
                creationTimeSeconds = 1_700_000_000L,
                problem = CfProblemDto(contestId = 1950, index = "A", name = "A"),
                author = CfPartyDto(participantType = "CONTESTANT"),
                verdict = "OK"
            ),
            CfSubmissionDto(
                id = 2L,
                contestId = 1951,
                creationTimeSeconds = 1_700_000_000L,
                problem = CfProblemDto(contestId = 1951, index = "B", name = "B"),
                author = CfPartyDto(participantType = "OUT_OF_COMPETITION"),
                verdict = "WRONG_ANSWER"
            ),
            CfSubmissionDto(
                id = 3L,
                contestId = 1952,
                creationTimeSeconds = 1_700_000_000L,
                problem = CfProblemDto(contestId = 1952, index = "C", name = "C"),
                author = CfPartyDto(participantType = "PRACTICE"),
                verdict = "OK"
            ),
            CfSubmissionDto(
                id = 4L,
                contestId = 1953,
                creationTimeSeconds = 1_700_000_000L,
                problem = CfProblemDto(contestId = 1953, index = "A", name = "A"),
                author = CfPartyDto(participantType = "VIRTUAL"),
                verdict = "OK"
            )
        )

        val ids = IceRepository.extractCodeforcesParticipatedContestIds(submissions)
        assertEquals(setOf("1950", "1951"), ids)
    }
}

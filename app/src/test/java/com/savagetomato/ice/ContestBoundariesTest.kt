package com.savagetomato.ice

import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.data.repository.fetchAtCoderHistory
import kotlinx.coroutines.runBlocking
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.widget.upcomingContest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContestBoundariesTest {
    @Test
    fun widgetSkipsStartedContestsEvenWhenRefreshIsLate() {
        val first = Contest("a", Platform.ATCODER, "A", 100L, 90L, "")
        val second = first.copy(id = "b", startTimeSeconds = 150L)
        val contests = listOf(second, first)
        assertEquals(first, upcomingContest(contests, 99))
        assertEquals(second, upcomingContest(contests, 100))
        assertEquals(second, upcomingContest(contests, 126))
        assertNull(upcomingContest(contests, 160))
    }

    @Test
    fun atCoderCountsFirstAcceptanceAcrossContestAndPractice() = runBlocking {
        fun submission(time: Long, problem: String, result: String = "AC") =
            KenkooooSubmissionDto(time, time, problem, "abc", result)
        val attempts = listOf(
            submission(98, "a", "WA"), submission(99, "early"), submission(100, "a"), submission(110, "a"),
            submission(120, "b", "WA"), submission(159, "c"), submission(160, "late"),
            submission(130, "other").copy(contestId = "other")
        )
        val solves = fetchAtCoderHistory() { attempts.reversed() }
        assertEquals(setOf("b"), solves.attempted)
        assertEquals(listOf(99L, 100L, 130L, 159L, 160L), solves.solved.map { it.epochSecond })
    }
}

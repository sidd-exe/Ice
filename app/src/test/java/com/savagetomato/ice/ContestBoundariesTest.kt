package com.savagetomato.ice

import com.savagetomato.ice.data.remote.KenkooooContestDto
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.data.repository.atCoderContestSolvedCount
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.widget.ContestWidgetSchedule
import com.savagetomato.ice.widget.upcomingContest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContestBoundariesTest {
    @Test
    fun countdownKeepsTheLastSecondAndStopsAtZero() {
        assertNull(ContestWidgetSchedule.finalLabel(5001))
        assertEquals("00:00:05", ContestWidgetSchedule.finalLabel(5000))
        assertEquals("00:00:02", ContestWidgetSchedule.finalLabel(1001))
        assertEquals("00:00:01", ContestWidgetSchedule.finalLabel(1))
        assertEquals("00:00:00", ContestWidgetSchedule.finalLabel(0))
        assertEquals("00:00:00", ContestWidgetSchedule.finalLabel(-12000))
    }

    @Test
    fun widgetSkipsStartedContestsEvenWhenRefreshIsLate() {
        val first = Contest("a", Platform.ATCODER, "A", 100L, 90L, "")
        val second = first.copy(id = "b", startTimeSeconds = 150L)
        val contests = listOf(second, first)
        assertEquals(first, upcomingContest(contests, 99))
        assertEquals(second, upcomingContest(contests, 100))
        assertNull(upcomingContest(contests, 160))
    }

    @Test
    fun atCoderCountsUniqueAcceptancesWithinTheirOwnContest() {
        val contest = KenkooooContestDto("abc", 100, 60)
        fun submission(time: Long, problem: String, result: String = "AC") =
            KenkooooSubmissionDto(time, time, problem, "abc", result)
        val attempts = listOf(
            submission(99, "early"), submission(100, "a"), submission(110, "a"),
            submission(120, "b", "WA"), submission(159, "c"), submission(160, "late"),
            submission(130, "other").copy(contestId = "other")
        )
        assertEquals(2, atCoderContestSolvedCount(attempts, listOf(contest)))
    }
}

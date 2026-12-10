package com.savagetomato.ice

import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.notification.calculatePracticeStreak
import com.savagetomato.ice.notification.shouldSkipPracticeReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PracticeReminderLogicTest {

    private fun queueItem(id: String, verified: Boolean) = PracticeQueueEntity(
        id = id,
        assignedDate = "2026-12-09",
        platform = "CODEFORCES",
        problemId = id,
        contestId = "1900",
        problemIndex = "A",
        title = "Sample",
        difficulty = 1200,
        tagsCsv = "dp",
        url = "https://codeforces.com/problemset/problem/1900/A",
        verified = verified,
        verifiedAtMillis = if (verified) 1000L else null,
        orderIndex = 0
    )

    @Test
    fun skipsWhenAllQueueItemsAreVerified() {
        val queue = listOf(
            queueItem("p1", verified = true),
            queueItem("p2", verified = true)
        )
        assertTrue(
            shouldSkipPracticeReminder(
                queueItems = queue,
                todayHistoryCount = 2,
                targetCount = 3
            )
        )
    }

    @Test
    fun skipsWhenTodayHistoryMeetsTargetEvenIfQueueEmpty() {
        assertTrue(
            shouldSkipPracticeReminder(
                queueItems = emptyList(),
                todayHistoryCount = 3,
                targetCount = 3
            )
        )
    }

    @Test
    fun doesNotSkipWhenUnsolvedQueueItemsRemainAndTargetNotMet() {
        val queue = listOf(
            queueItem("p1", verified = true),
            queueItem("p2", verified = false)
        )
        assertFalse(
            shouldSkipPracticeReminder(
                queueItems = queue,
                todayHistoryCount = 1,
                targetCount = 2
            )
        )
    }

    @Test
    fun calculatesStreakAcrossConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 9)
        val dates = setOf(
            today,
            today.minusDays(1),
            today.minusDays(2),
            today.minusDays(4) // gap on minusDays(3)
        )
        assertEquals(3, calculatePracticeStreak(dates, today))
    }

    @Test
    fun contestOrderDoesNotSkipWhenLadderProblemsRemainDespiteEmptyQueue() {
        assertFalse(
            shouldSkipPracticeReminder(
                queueItems = emptyList(),
                todayHistoryCount = 0,
                targetCount = 3,
                sourceMode = PracticeSourceMode.CONTEST_ORDER,
                ladderRemainingCount = 4
            )
        )
    }

    @Test
    fun contestOrderSkipsWhenAllLadderProblemsAreSolved() {
        assertTrue(
            shouldSkipPracticeReminder(
                queueItems = emptyList(),
                todayHistoryCount = 0,
                targetCount = 3,
                sourceMode = PracticeSourceMode.CONTEST_ORDER,
                ladderRemainingCount = 0
            )
        )
    }
}

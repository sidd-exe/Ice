package com.savagetomato.ice

import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.widget.WidgetKind
import com.savagetomato.ice.widget.heatmapDays
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WidgetHeatmapTest {
    @Test
    fun difficultyUsesDailyPeakAndIgnoresUnknownRatings() {
        val today = LocalDate.now()
        val timestamp = today.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
        val problems = listOf(
            SolvedProblem("a", Platform.CODEFORCES, "A", 800, timestamp),
            SolvedProblem("b", Platform.ATCODER, "B", 1600, timestamp),
            SolvedProblem("c", Platform.CODEFORCES, "C", null, timestamp)
        )
        assertEquals(mapOf(today to 1600), heatmapDays(WidgetKind.DIFFICULTY, DashboardData(solvedProblems = problems)))
    }

    @Test
    fun activityIncludesContestOnlyDaysAndExcludesOldDays() {
        val today = LocalDate.now()
        val days = listOf(ActivityDay(today, 0, 1f, true), ActivityDay(today.minusDays(365), 1, 1f, false))
        assertEquals(mapOf(today to 1), heatmapDays(WidgetKind.ACTIVITY, DashboardData(activityDays = days)))
    }
}
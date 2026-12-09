package com.savagetomato.ice

import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.ui.dashboard.InsightsTimeframe
import com.savagetomato.ice.ui.dashboard.PlatformInsightsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class PlatformInsightsCalculatorTest {

    @Test
    fun timeframeMetricsFilterCorrectlyAcrossWindows() {
        val today = LocalDate.of(2026, 12, 9)
        val zone = ZoneOffset.UTC
        val nowSeconds = today.atStartOfDay(zone).plusHours(12).toEpochSecond()
        val day = 86_400L

        val solved = listOf(
            SolvedProblem("p1", Platform.CODEFORCES, "A", 1200, nowSeconds - 2 * day),     // within 1W
            SolvedProblem("p2", Platform.CODEFORCES, "B", 1400, nowSeconds - 2 * day),     // same day as p1
            SolvedProblem("p3", Platform.CODEFORCES, "C", 1500, nowSeconds - 15 * day),    // within 1M
            SolvedProblem("p4", Platform.CODEFORCES, "D", 1600, nowSeconds - 90 * day),    // within 6M
            SolvedProblem("p5", Platform.CODEFORCES, "E", 1700, nowSeconds - 450 * day)    // only ALL
        )

        val ratings = listOf(
            RatingPoint(Platform.CODEFORCES, "c1", "R1", nowSeconds - 20 * day, 1500, 1450, 1200),
            RatingPoint(Platform.CODEFORCES, "c2", "R2", nowSeconds - 3 * day, 1540, 1500, 900)
        )

        val oneWeek = PlatformInsightsCalculator.computeTimeframeMetrics(
            timeframe = InsightsTimeframe.ONE_WEEK,
            solvedProblems = solved,
            ratingHistory = ratings,
            today = today,
            zone = zone
        )
        assertEquals(2, oneWeek.solvedCount)
        assertEquals(2, oneWeek.activeDays)
        assertEquals(1, oneWeek.ratedContests)
        assertEquals(40, oneWeek.netRatingDelta)

        val oneMonth = PlatformInsightsCalculator.computeTimeframeMetrics(
            timeframe = InsightsTimeframe.ONE_MONTH,
            solvedProblems = solved,
            ratingHistory = ratings,
            today = today,
            zone = zone
        )
        assertEquals(3, oneMonth.solvedCount)
        assertEquals(4, oneMonth.activeDays)
        assertEquals(2, oneMonth.ratedContests)
        assertEquals(90, oneMonth.netRatingDelta)

        val all = PlatformInsightsCalculator.computeTimeframeMetrics(
            timeframe = InsightsTimeframe.ALL,
            solvedProblems = solved,
            ratingHistory = ratings,
            today = today,
            zone = zone
        )
        assertEquals(5, all.solvedCount)
        assertEquals(6, all.activeDays)
    }

    @Test
    fun percentileEstimationIsMonotonicAndBounded() {
        val cfLow = PlatformInsightsCalculator.estimateGlobalPercentile(Platform.CODEFORCES, 900)
        val cfMid = PlatformInsightsCalculator.estimateGlobalPercentile(Platform.CODEFORCES, 1500)
        val cfHigh = PlatformInsightsCalculator.estimateGlobalPercentile(Platform.CODEFORCES, 2400)

        assertTrue(cfLow.topPercent > cfMid.topPercent)
        assertTrue(cfMid.topPercent > cfHigh.topPercent)
        assertTrue(cfHigh.topPercent >= 0.01)
        assertTrue(cfLow.topPercent <= 99.9)

        val acMid = PlatformInsightsCalculator.estimateGlobalPercentile(Platform.ATCODER, 1200)
        val acHigh = PlatformInsightsCalculator.estimateGlobalPercentile(Platform.ATCODER, 2400)
        assertTrue(acMid.topPercent > acHigh.topPercent)
    }
}

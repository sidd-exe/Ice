package com.savagetomato.ice

import com.savagetomato.ice.data.repository.dashboardDataForHandles
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.widget.WidgetKind
import com.savagetomato.ice.widget.heatmapDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DashboardDataForHandlesTest {
    private val now = Instant.now().epochSecond
    private val cf = PlatformProfile(Platform.CODEFORCES, "CfUser", rating = 1250)
    private val ac = PlatformProfile(Platform.ATCODER, "acUser", rating = 700, solvedCount = 1)

    @Test
    fun staleContestCountIncludesUnratedPracticeAndOlderSolves() {
        val practice = acProblem.copy(id = "ac_practice", rating = null)
        val older = acProblem.copy(id = "ac_older", solvedAtSeconds = now - 400L * 86400)
        val data = dashboardDataForHandles(
            cf.handle, ac.handle, listOf(cf, ac), emptyList(),
            listOf(cfProblem, acProblem, practice, older), null
        )
        assertEquals(3, data.acProfile?.solvedCount)
        assertEquals(3, data.activityDays.last().solvedCount)
    }
    private val cfPoint = RatingPoint(Platform.CODEFORCES, "cf", "CF contest", now, 1250, 1200, 33)
    private val acPoint = RatingPoint(Platform.ATCODER, "ac", "AC contest", now, 700, 640, 45)
    private val cfProblem = SolvedProblem("cf", Platform.CODEFORCES, "CF solve", 1300, now)
    private val acProblem = SolvedProblem("ac", Platform.ATCODER, "AC solve", 900, now)

    private fun dashboard(cfHandle: String, acHandle: String) = dashboardDataForHandles(
        cfHandle, acHandle, listOf(cf, ac), listOf(cfPoint, acPoint), listOf(cfProblem, acProblem), null
    )

    @Test
    fun codeforcesOnlyUsesMatchingAccountAndHistory() {
        val data = dashboard("cfuser", "")
        assertEquals(cf, data.cfProfile)
        assertNull(data.acProfile)
        assertEquals(listOf(cfPoint), data.ratingHistory)
        assertEquals(listOf(cfProblem), data.solvedProblems)
        assertEquals(1, data.activityDays.last().solvedCount)
    }

    @Test
    fun atCoderOnlyOmitsCodeforcesFromBothHeatmaps() {
        val data = dashboard("", "acUser")
        assertNull(data.cfProfile)
        assertEquals(ac, data.acProfile)
        assertEquals(listOf(acPoint), data.ratingHistory)
        assertEquals(listOf(acProblem), data.solvedProblems)
        assertEquals(mapOf(LocalDate.now() to 900), heatmapDays(WidgetKind.DIFFICULTY, data))
        assertEquals(1, data.activityDays.last().solvedCount)
    }

    @Test
    fun bothAccountsContributeToSharedWidgets() {
        val data = dashboard("CfUser", "acUser")
        assertEquals(listOf(cfPoint, acPoint), data.ratingHistory)
        assertEquals(2, data.activityDays.last().solvedCount)
        assertEquals(mapOf(LocalDate.now() to 1300), heatmapDays(WidgetKind.DIFFICULTY, data))
    }

    @Test
    fun removingBothHandlesSuppressesCachedData() {
        val data = dashboard("", "")
        assertNull(data.cfProfile)
        assertNull(data.acProfile)
        assertTrue(data.ratingHistory.isEmpty())
        assertTrue(data.solvedProblems.isEmpty())
        assertTrue(heatmapDays(WidgetKind.ACTIVITY, data).isEmpty())
        assertTrue(heatmapDays(WidgetKind.DIFFICULTY, data).isEmpty())
    }

    @Test
    fun changedHandleHidesOldCacheWhileUnchangedAccountRemainsVisible() {
        val data = dashboard("newCfUser", "acUser")
        assertEquals("newCfUser", data.cfHandle)
        assertNull(data.cfProfile)
        assertEquals(ac, data.acProfile)
        assertEquals(listOf(acPoint), data.ratingHistory)
        assertEquals(listOf(acProblem), data.solvedProblems)
    }

    @Test
    fun unratedAccountCanStillContributeActivityWithoutDifficulty() {
        val unrated = cf.copy(rating = null)
        val data = dashboardDataForHandles(
            cf.handle, "", listOf(unrated), emptyList(), listOf(cfProblem.copy(rating = null)), null
        )
        assertEquals(unrated, data.cfProfile)
        assertTrue(data.ratingHistory.isEmpty())
        assertEquals(1, heatmapDays(WidgetKind.ACTIVITY, data).size)
        assertTrue(heatmapDays(WidgetKind.DIFFICULTY, data).isEmpty())
    }
}
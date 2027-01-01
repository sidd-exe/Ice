package com.savagetomato.ice

import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.PracticeGeneratorPreferences
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.practice.training.PracticeQueueSelector
import com.savagetomato.ice.data.local.SolvedProblemEntity
import com.savagetomato.ice.data.local.problemDifficulty
import com.savagetomato.ice.ui.practice.problemset.AcDifficultyTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticeQueueSelectorTest {

    private fun cfProblem(
        id: String,
        rating: Int?,
        tags: String = "dp,greedy"
    ) = CatalogProblemEntity(
        id = id,
        platform = Platform.CODEFORCES.name,
        contestId = "CF_1900",
        rawContestId = "1900",
        problemIndex = "A",
        title = "Problem $id",
        rating = rating,
        tagsCsv = tags,
        url = "https://codeforces.com/problemset/problem/1900/A"
    )

    private fun acProblem(
        id: String,
        rating: Int?
    ) = CatalogProblemEntity(
        id = id,
        platform = Platform.ATCODER.name,
        contestId = "AC_abc350",
        rawContestId = "abc350",
        problemIndex = "C",
        title = "AC $id",
        rating = rating,
        tagsCsv = "",
        url = "https://atcoder.jp/contests/abc350/tasks/abc350_c"
    )

    @Test
    fun negativeModelEstimateMatchesGrayTierAndPracticeBounds() {
        val easy = acProblem("ac_easy", -100)
        assertTrue(AcDifficultyTier.GRAY.matches(easy.problemDifficulty))
        val selected = PracticeQueueSelector.selectQueueProblems(
            candidates = listOf(easy, acProblem("ac_unknown", null), acProblem("ac_zero", 0)),
            solvedProblemIds = emptySet(),
            attemptedProblemIds = emptySet(),
            preferences = PracticeGeneratorPreferences(
                platformScope = PracticePlatformScope.AC,
                minDifficulty = 100,
                maxDifficulty = 120,
                autoScaleToRating = false
            ),
            cfUserRating = null,
            acUserRating = null
        )
        assertEquals(listOf(easy), selected)
    }

    @Test
    fun catalogAndSolvedProblemsUseTheSameAtCoderScale() {
        for ((raw, expected) in listOf(null to null, -500 to 42, -100 to 115, 0 to 147,
            200 to 243, 399 to 399, 400 to 400, 800 to 800)) {
            val row = acProblem("ac_1", raw)
            assertEquals(expected, row.problemDifficulty)
            assertEquals(raw, row.rating)
            val solved = SolvedProblemEntity(row.id, row.platform, row.title, raw, 0L)
            assertEquals(expected, solved.toDomain().rating)
            assertEquals(raw, cfProblem("cf_1", raw).problemDifficulty)
        }
    }

    @Test
    fun selectsUnsolvedWithinDifficultyAndTagsExcludingSolvedAndAttempted() {
        val catalog = listOf(
            cfProblem("CF_1", 1200, "dp,graphs"),
            cfProblem("CF_2", 1400, "dp,math"),
            cfProblem("CF_3", 1500, "dp,implementation"), // excluded tag
            cfProblem("CF_4", 2200, "dp"), // out of range
            cfProblem("CF_5", 1300, "greedy"), // missing included tag
            cfProblem("CF_6", 1350, "dp"), // solved
            cfProblem("CF_7", 1450, "dp"), // attempted
            acProblem("AC_1", 1300) // excluded by CF scope
        )

        val prefs = PracticeGeneratorPreferences(
            questionCount = 5,
            platformScope = PracticePlatformScope.CF,
            minDifficulty = 1100,
            maxDifficulty = 1600,
            autoScaleToRating = false,
            skipAttempted = true,
            includedTags = setOf("dp"),
            excludedTags = setOf("implementation")
        )

        val selected = PracticeQueueSelector.selectQueueProblems(
            candidates = catalog,
            solvedProblemIds = setOf("CF_6"),
            attemptedProblemIds = setOf("CF_7"),
            preferences = prefs,
            cfUserRating = null,
            acUserRating = null,
            random = Random(42)
        )

        val selectedIds = selected.map { it.id }.toSet()
        assertEquals(setOf("CF_1", "CF_2"), selectedIds)
        assertFalse("CF_6" in selectedIds)
        assertFalse("CF_7" in selectedIds)
        assertFalse("AC_1" in selectedIds)
    }

    @Test
    fun autoScaleCentersAroundUserRating() {
        val prefs = PracticeGeneratorPreferences(
            autoScaleToRating = true,
            minDifficulty = 800,
            maxDifficulty = 1200
        )

        val cfBounds = PracticeQueueSelector.effectiveDifficultyBounds(
            platform = Platform.CODEFORCES,
            preferences = prefs,
            cfUserRating = 1600,
            acUserRating = null
        )
        assertEquals(1400, cfBounds.first)
        assertEquals(1900, cfBounds.last)

        val fallbackBounds = PracticeQueueSelector.effectiveDifficultyBounds(
            platform = Platform.CODEFORCES,
            preferences = prefs,
            cfUserRating = null,
            acUserRating = null
        )
        assertEquals(800, fallbackBounds.first)
        assertEquals(1200, fallbackBounds.last)
    }

    @Test
    fun respectsQuestionCountCap() {
        val catalog = (1..20).map { idx ->
            cfProblem("CF_$idx", 1000 + idx * 10, "math")
        }
        val prefs = PracticeGeneratorPreferences(
            questionCount = 4,
            platformScope = PracticePlatformScope.BOTH,
            minDifficulty = 800,
            maxDifficulty = 2000,
            autoScaleToRating = false
        )

        val selected = PracticeQueueSelector.selectQueueProblems(
            candidates = catalog,
            solvedProblemIds = emptySet(),
            attemptedProblemIds = emptySet(),
            preferences = prefs,
            cfUserRating = null,
            acUserRating = null,
            random = Random(7)
        )

        assertEquals(4, selected.size)
        assertTrue(selected.all { it.id.startsWith("CF_") })
    }

    @Test
    fun resolveQueueVerificationsChecksSmartMixAndRevisitAcrossFullRefresh() {
        val now = 1_700_000_000_000L
        val smartQueue = listOf(
            PracticeQueueEntity("q1", "2026-12-09", Platform.CODEFORCES.name, "cf_1900_A", "1900", "A", "A", 800, "", "", verified = false),
            PracticeQueueEntity("q2", "2026-12-09", Platform.ATCODER.name, "ac_abc350_a", "abc350", "A", "A", 400, "", "", verified = false)
        )
        val revisit = listOf(
            RevisitProblemEntity("cf_900_C", Platform.CODEFORCES.name, "900", "C", "C", 1500, "", "", addedAtMillis = now - 1_000L, mastered = false)
        )

        val result = PracticeQueueSelector.resolveQueueVerifications(
            unverifiedQueue = smartQueue,
            activeRevisit = revisit,
            solvedIds = setOf("cf_1900_A", "cf_950_A", "cf_950_B", "cf_900_C"),
            nowMillis = now,
            forceFullCheck = true
        )

        assertEquals(listOf("cf_1900_A"), result.verifiedQueueItems.map { it.problemId })
        assertEquals(listOf("cf_900_C"), result.masteredRevisitItems.map { it.problemId })
        assertEquals(2, result.totalVerifiedCount)
    }
}

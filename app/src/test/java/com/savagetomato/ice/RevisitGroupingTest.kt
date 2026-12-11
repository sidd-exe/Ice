package com.savagetomato.ice

import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitGrouping
import com.savagetomato.ice.data.preferences.RevisitMastery
import com.savagetomato.ice.data.preferences.RevisitPlatform
import com.savagetomato.ice.data.preferences.RevisitSort
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.ui.practice.revisit.groupRevisitProblems
import com.savagetomato.ice.ui.practice.revisit.pendingRevisitProblems
import org.junit.Assert.assertEquals
import org.junit.Test

class RevisitGroupingTest {
    private val cf = RevisitProblemEntity(
        "cf_1950_A", "CODEFORCES", "cf_1950", "A", "Problem A", 900, "dp, graphs, dp", "", 1L
    )
    private val ac = RevisitProblemEntity(
        "ac_abc350_a", "ATCODER", "abc350", "A", "Problem A", null, "", "", 2L, mastered = true
    )

    @Test
    fun resolvesLegacyContestIdsAndFallsBackToTheLocalIdentifier() {
        val catalog = listOf(CatalogContestEntity("cf_1950", "1950", "CODEFORCES", "Round 950", 0L, "CF_DIV_2"))
        val sections = groupRevisitProblems(listOf(cf, ac), catalog, RevisitViewOptions(mastery = RevisitMastery.ALL)).keys.toList()

        assertEquals(listOf("abc350", "Round 950"), sections.map { it.title })
        assertEquals("Codeforces · 1950", sections.last().label)
    }

    @Test
    fun groupsEachDistinctTagAndKeepsAnUntaggedGroup() {
        val options = RevisitViewOptions(grouping = RevisitGrouping.TAG, mastery = RevisitMastery.ALL)
        val groups = groupRevisitProblems(listOf(cf, ac), emptyList(), options)

        assertEquals(listOf("Untagged", "dp", "graphs"), groups.keys.map { it.title })
        assertEquals(listOf(ac, cf, cf), groups.values.flatten())
    }

    @Test
    fun filtersByPlatformAndMasteryAndSortsRatingsWithUnratedLast() {
        val options = RevisitViewOptions(grouping = RevisitGrouping.RATING, sort = RevisitSort.DIFFICULTY, mastery = RevisitMastery.ALL)
        val saved = listOf(ac, cf)
        val groups = groupRevisitProblems(saved, emptyList(), options)

        assertEquals(listOf("800 – 999", "Unrated"), groups.keys.map { it.title })
        val filtered = groupRevisitProblems(
            saved, emptyList(), options.copy(platform = RevisitPlatform.ATCODER, mastery = RevisitMastery.MASTERED)
        )
        assertEquals(listOf(ac), filtered.values.flatten())
    }

    @Test
    fun matchesAnySelectedTopicAndCombinesWithPlatformAndStatus() {
        val another = ac.copy(tagsCsv = " Combinatorics, GRAPHS ")
        val selected = RevisitViewOptions(topics = setOf("dp", "combinatorics"), mastery = RevisitMastery.ALL)
        val matches = groupRevisitProblems(listOf(cf, another), emptyList(), selected)
        assertEquals(listOf(another, cf), matches.values.flatten())

        val filtered = groupRevisitProblems(
            listOf(cf, another),
            emptyList(),
            selected.copy(platform = RevisitPlatform.CODEFORCES, mastery = RevisitMastery.TO_REVISIT),
        )
        assertEquals(listOf(cf), filtered.values.flatten())
    }
    @Test
    fun randomCandidatesMatchTopicFiltersAndExcludeMasteredAndDuplicateProblems() {
        val bookmarked = cf.copy(url = "https://codeforces.com/contest/1950/problem/A")
        val mastered = ac.copy(tagsCsv = "dp", url = "https://atcoder.jp/contests/abc350/tasks/abc350_a")
        val outsideTopics = bookmarked.copy(problemId = "different", tagsCsv = "math")
        val options = RevisitViewOptions(grouping = RevisitGrouping.TAG, topics = setOf("dp", "graphs"))

        val groups = groupRevisitProblems(listOf(bookmarked, mastered, outsideTopics), emptyList(), options)
        assertEquals(listOf(bookmarked), pendingRevisitProblems(groups.values))
    }
}

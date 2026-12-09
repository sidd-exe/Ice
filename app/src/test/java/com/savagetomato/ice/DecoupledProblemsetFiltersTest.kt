package com.savagetomato.ice

import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.ui.practice.problemset.ALL_CODEFORCES_TAGS
import com.savagetomato.ice.ui.practice.problemset.DecoupledProblemsetFilters
import com.savagetomato.ice.ui.practice.problemset.buildCodeforcesTagCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DecoupledProblemsetFiltersTest {

    @Test
    fun fullCodeforcesTagCatalogContainsAllOfficialTagsPlusCachedUnion() {
        assertTrue(ALL_CODEFORCES_TAGS.size >= 37)
        assertTrue("dp" in ALL_CODEFORCES_TAGS)
        assertTrue("2-sat" in ALL_CODEFORCES_TAGS)
        assertTrue("chinese remainder theorem" in ALL_CODEFORCES_TAGS)
        assertTrue("*special" in ALL_CODEFORCES_TAGS)

        val unioned = buildCodeforcesTagCatalog(listOf("custom_cached_tag", "dp"))
        assertTrue("custom_cached_tag" in unioned)
        assertEquals(unioned.distinct().size, unioned.size)
    }

    @Test
    fun switchingBetweenCodeforcesAndAtCoderKeepsFiltersIsolated() {
        val initial = DecoupledProblemsetFilters(activePlatform = Platform.CODEFORCES)
            .withLegacyFilterUpdate(
                DecoupledProblemsetFilters(activePlatform = Platform.CODEFORCES).toLegacyFilterState().copy(
                    cfCategory = CfCategory.DIV_2,
                    minRating = 1200,
                    maxRating = 1800,
                    selectedTags = setOf("dp", "graphs"),
                    hideSolved = true
                )
            )

        // Switch to AtCoder and apply AtCoder-specific filters
        val onAtCoder = initial.copy(activePlatform = Platform.ATCODER)
            .withLegacyFilterUpdate(
                initial.copy(activePlatform = Platform.ATCODER).toLegacyFilterState().copy(
                    platform = Platform.ATCODER,
                    acCategory = AcCategory.ARC,
                    minRating = 800,
                    maxRating = 1600,
                    hideSolved = false
                )
            )

        // Switch back to Codeforces — CF filters must remain intact
        val backToCf = onAtCoder.copy(activePlatform = Platform.CODEFORCES).toLegacyFilterState()
        assertEquals(CfCategory.DIV_2, backToCf.cfCategory)
        assertEquals(1200, backToCf.minRating)
        assertEquals(1800, backToCf.maxRating)
        assertEquals(setOf("dp", "graphs"), backToCf.selectedTags)
        assertTrue(backToCf.hideSolved)

        // Resetting AtCoder must not affect Codeforces
        val afterAcReset = onAtCoder.resetFor(Platform.ATCODER)
        val cfAfterAcReset = afterAcReset.copy(activePlatform = Platform.CODEFORCES).toLegacyFilterState()
        assertEquals(setOf("dp", "graphs"), cfAfterAcReset.selectedTags)
        assertEquals(1200, cfAfterAcReset.minRating)
    }

    @Test
    fun searchQueryClearsWithoutMutatingSavedPlatformFilters() {
        val withSearch = DecoupledProblemsetFilters(
            activePlatform = Platform.CODEFORCES,
            searchQuery = "1950C"
        ).withLegacyFilterUpdate(
            DecoupledProblemsetFilters(activePlatform = Platform.CODEFORCES).toLegacyFilterState().copy(
                searchQuery = "1950C",
                selectedTags = setOf("greedy")
            )
        )

        val cleared = withSearch.copy(searchQuery = "")
        assertEquals("", cleared.searchQuery)
        assertEquals("", cleared.toLegacyFilterState().searchQuery)
        assertEquals(setOf("greedy"), cleared.cf.selectedTags)
    }

    @Test
    fun twelveThemePalettesAreAvailableInBalancedPagesOfThree() {
        assertEquals(12, ThemePalette.entries.size)
        assertEquals(ThemePalette.GLACIAL_ICE, ThemePalette.entries.first())
        assertEquals(0, ThemePalette.entries.size % 3)
        assertEquals(PlatformFilter.entries.size, 3)
    }
}

package com.savagetomato.ice

import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.ui.dashboard.DashboardViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.cancel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.ui.dashboard.findBannerContest
import com.savagetomato.ice.ui.contests.ContestItemUiModel
import com.savagetomato.ice.ui.contests.contestTimeline
import com.savagetomato.ice.ui.contests.TimelineBucket
import java.time.ZoneOffset

class DashboardViewModelTest {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun cancelledRefreshClearsProgressWithoutError() = runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val finish = kotlinx.coroutines.CompletableDeferred<Unit>()
        val vm = DashboardViewModel(
            MutableStateFlow(sampleDashboardData()), MutableStateFlow(emptyList()),
            MutableStateFlow(UserSettings()), {
                finish.await()
                throw kotlinx.coroutines.CancellationException("cancelled refresh")
            }, autoSyncOnInit = false
        )
        try {
            vm.refresh()
            withTimeout(5000) { vm.uiState.first { it.isRefreshing } }
            finish.complete(Unit)
            val state = withTimeout(5000) { vm.uiState.first { !it.isRefreshing } }
            assertEquals(null, state.errorMessage)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun bannerAndTimelineAdvanceWithoutNewRows() {
        val first = Contest("1", Platform.ATCODER, "First", 259200, 60, "")
        val second = first.copy(id = "2", startTimeSeconds = 259260)
        val contests = listOf(first, second)
        fun banner(now: Long) = findBannerContest(now, contests, sampleDashboardData(), PlatformFilter.ALL)
        assertEquals(null, banner(86399))
        assertEquals(first, banner(86400))
        assertEquals(second, banner(259260))
        val items = contests.map { ContestItemUiModel(it, "", false, null) }
        fun timeline(now: Long) = contestTimeline(items, now, ZoneOffset.UTC)
        assertEquals(TimelineBucket.THIS_WEEK, timeline(259199).sections.single().bucket)
        assertEquals(TimelineBucket.TODAY, timeline(259200).sections.single().bucket)
        assertEquals(second, timeline(259260).spotlight?.contest)
        assertEquals(null, timeline(259320).spotlight)
    }


    private fun sampleDashboardData(): DashboardData = DashboardData(
        cfHandle = "tourist",
        acHandle = "rng_58",
        cfProfile = PlatformProfile(
            platform = Platform.CODEFORCES,
            handle = "tourist",
            rating = 3500,
            maxRating = 3900,
            rank = "Legendary Grandmaster",
            avatarUrl = null,
            solvedCount = 200
        ),
        acProfile = PlatformProfile(
            platform = Platform.ATCODER,
            handle = "rng_58",
            rating = 3200,
            maxRating = 3400,
            rank = "Red",
            avatarUrl = null,
            solvedCount = 80
        ),
        ratingHistory = listOf(
            RatingPoint(Platform.CODEFORCES, "1900", "Round 900", 1_700_000_000L, 3500, 3450, 1),
            RatingPoint(Platform.ATCODER, "abc350", "ABC 350", 1_700_100_000L, 3200, 3180, 2)
        ),
        solvedProblems = listOf(
            SolvedProblem("cf_1900_A", Platform.CODEFORCES, "CF Problem", 1200, 1_700_000_000L),
            SolvedProblem("ac_abc350_a", Platform.ATCODER, "AC Problem", 1000, 1_700_100_000L)
        ),
        activityDays = emptyList(),
        lastSyncedMillis = 1_700_200_000L
    )

    @Test
    fun selectFilterUpdatesUiStateAcrossRepeatedEmissionsAndResubscription() = runBlocking {
        val dataFlow = MutableStateFlow(sampleDashboardData())
        val contestsFlow = MutableStateFlow(emptyList<com.savagetomato.ice.domain.model.Contest>())
        val settingsFlow = MutableStateFlow(UserSettings(cfHandle = "tourist", acHandle = "rng_58"))

        val viewModel = DashboardViewModel(
            dashboardDataFlow = dataFlow,
            upcomingContestsFlow = contestsFlow,
            settingsFlow = settingsFlow,
            syncAllAction = { Result.success(Unit) },
            autoSyncOnInit = false
        )

        // First subscription cycle (initial launch)
        val firstCollector = launch { viewModel.uiState.collect {} }

        val initialState = withTimeout(5_000L) {
            viewModel.uiState.first { it.dashboardData != null }
        }
        assertEquals(PlatformFilter.ALL, initialState.selectedFilter)
        assertEquals(2, initialState.filteredRatingHistory.size)
        assertEquals(2, initialState.filteredSolvedProblems.size)

        // Switch to Codeforces
        viewModel.selectFilter(PlatformFilter.CODEFORCES)
        val cfState = withTimeout(5_000L) {
            viewModel.uiState.first { it.selectedFilter == PlatformFilter.CODEFORCES }
        }
        assertEquals(1, cfState.filteredRatingHistory.size)
        assertEquals(Platform.CODEFORCES, cfState.filteredRatingHistory.single().platform)
        assertEquals(1, cfState.filteredSolvedProblems.size)
        assertEquals(200, cfState.totalSolvedCount)

        // Simulate leaving Dashboard tab (stopping collection) then returning and re-subscribing
        firstCollector.cancel()

        // Emit upstream data update while paused on another tab
        dataFlow.value = sampleDashboardData().copy(lastSyncedMillis = 1_700_300_000L)

        // Re-subscribe when returning to Dashboard tab
        val secondCollector = launch { viewModel.uiState.collect {} }

        // Select AtCoder right after returning
        viewModel.selectFilter(PlatformFilter.ATCODER)
        val acState = withTimeout(5_000L) {
            viewModel.uiState.first {
                it.selectedFilter == PlatformFilter.ATCODER &&
                    it.dashboardData?.lastSyncedMillis == 1_700_300_000L
            }
        }
        assertEquals(1, acState.filteredRatingHistory.size)
        assertEquals(Platform.ATCODER, acState.filteredRatingHistory.single().platform)
        assertEquals(80, acState.totalSolvedCount)

        // Switch back to All
        viewModel.selectFilter(PlatformFilter.ALL)
        val allAgainState = withTimeout(5_000L) {
            viewModel.uiState.first { it.selectedFilter == PlatformFilter.ALL }
        }
        assertEquals(2, allAgainState.filteredRatingHistory.size)
        assertEquals(2, allAgainState.filteredSolvedProblems.size)

        secondCollector.cancel()
    }
}

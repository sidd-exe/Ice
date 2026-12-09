package com.savagetomato.ice.ui.contests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.resolveRatingRange
import com.savagetomato.ice.notification.ContestNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class ContestItemUiModel(
    val contest: Contest,
    val ratingRangeLabel: String,
    val isOutOfRange: Boolean,
    val warningMessage: String?
)

data class ContestsUiState(
    val selectedFilter: PlatformFilter = PlatformFilter.ALL,
    val hasCfHandle: Boolean = false,
    val hasAcHandle: Boolean = false,
    val contests: List<ContestItemUiModel> = emptyList(),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val leadTimeLabel: String = ReminderLeadTime.THIRTY_MIN.label,
    val spotlightSeed: Int = 0
)

class ContestsViewModel(
    private val repository: IceRepository,
    private val scheduler: ContestNotificationScheduler
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(PlatformFilter.ALL)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val spotlightSeed = MutableStateFlow(Random.nextInt(0, 10_000))
    private var latestSettings: UserSettings = UserSettings()

    val nowSeconds: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis() / 1000L)
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = System.currentTimeMillis() / 1000L
    )

    private val baseDataFlow = combine(
        repository.upcomingContestsFlow,
        repository.settingsFlow,
        repository.dashboardDataFlow
    ) { contests, settings, dashboard ->
        Triple(contests, settings, dashboard)
    }

    val uiState: StateFlow<ContestsUiState> = combine(
        baseDataFlow,
        selectedFilter,
        isRefreshing,
        errorMessage,
        spotlightSeed
    ) { (contests, settings, dashboard), filter, refreshing, error, seed ->
        latestSettings = settings
        val hasCf = settings.cfHandle.isNotBlank()
        val hasAc = settings.acHandle.isNotBlank()
        val effectiveFilter = when {
            hasCf && !hasAc -> PlatformFilter.CODEFORCES
            !hasCf && hasAc -> PlatformFilter.ATCODER
            else -> filter
        }

        val filteredContests = when (effectiveFilter) {
            PlatformFilter.ALL -> contests
            PlatformFilter.CODEFORCES -> contests.filter { it.platform == Platform.CODEFORCES }
            PlatformFilter.ATCODER -> contests.filter { it.platform == Platform.ATCODER }
        }

        val items = filteredContests.map { contest ->
            val range = contest.resolveRatingRange()
            val hasHandle = when (contest.platform) {
                Platform.CODEFORCES -> hasCf
                Platform.ATCODER -> hasAc
            }
            val userRating = when (contest.platform) {
                Platform.CODEFORCES -> dashboard.cfProfile?.rating
                Platform.ATCODER -> dashboard.acProfile?.rating
            }
            val belowMin = range.minRating != null && userRating != null && userRating < range.minRating
            val aboveMax = range.maxRating != null && userRating != null && userRating > range.maxRating
            val isOutOfRange = hasHandle && userRating != null && !range.isUnrated && !range.isAllRatings && (belowMin || aboveMax)
            val warningMessage = if (isOutOfRange) {
                "Your rating ($userRating) is outside this contest's rated range (${range.label})"
            } else {
                null
            }
            ContestItemUiModel(
                contest = contest,
                ratingRangeLabel = range.label,
                isOutOfRange = isOutOfRange,
                warningMessage = warningMessage
            )
        }

        ContestsUiState(
            selectedFilter = effectiveFilter,
            hasCfHandle = hasCf,
            hasAcHandle = hasAc,
            contests = items,
            isRefreshing = refreshing,
            errorMessage = error,
            leadTimeLabel = settings.reminderLeadTime.label,
            spotlightSeed = seed
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ContestsUiState()
    )

    init {
        syncContests(force = false)
    }

    fun setFilter(filter: PlatformFilter) {
        selectedFilter.value = filter
    }

    fun refresh() {
        spotlightSeed.update { prev ->
            var next = Random.nextInt(0, 10_000)
            if (next % 7 == prev % 7) {
                next = prev + 1
            }
            next
        }
        syncContests(force = true)
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun toggleReminder(contest: Contest) {
        viewModelScope.launch {
            if (contest.isReminderScheduled) {
                scheduler.cancelBelledContest(contest.id)
                repository.setContestReminder(contest.id, false)
            } else {
                scheduler.scheduleBelledContest(contest, latestSettings)
                repository.setContestReminder(contest.id, true)
            }
        }
    }

    private fun syncContests(force: Boolean) {
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            repository.syncContests(force = force)
                .onFailure { throwable ->
                    errorMessage.value = throwable.message ?: "Failed to sync contests"
                }
            isRefreshing.value = false
        }
    }

    class Factory(
        private val repository: IceRepository,
        private val scheduler: ContestNotificationScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ContestsViewModel(repository, scheduler) as T
        }
    }
}

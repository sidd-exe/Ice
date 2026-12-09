package com.savagetomato.ice.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.RatingBucket
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DashboardUiState(
    val selectedFilter: PlatformFilter = PlatformFilter.ALL,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val dashboardData: DashboardData? = null,
    val selectedDay: ActivityDay? = null,
    val selectedDayHighestRating: Int? = null,
    val selectedRatingHeatmapDate: LocalDate? = null,
    val selectedRatingPoint: RatingPoint? = null,
    val filteredRatingHistory: List<RatingPoint> = emptyList(),
    val filteredSolvedProblems: List<SolvedProblem> = emptyList(),
    val filteredActivityDays: List<ActivityDay> = emptyList(),
    val highestRatingByDate: Map<LocalDate, Int> = emptyMap(),
    val solvedProblemsByDate: Map<LocalDate, List<SolvedProblem>> = emptyMap(),
    val cfRatingBuckets: List<RatingBucket> = emptyList(),
    val acRatingBuckets: List<RatingBucket> = emptyList(),
    val totalSolvedCount: Int = 0,
    val solvedThisMonthCount: Int = 0,
    val activeDaysCount: Int = 0,
    val maxStreakDays: Int = 0,
    val ratedContestsCount: Int = 0,
    val highlightedContest: Contest? = null,
    val dismissedBannerContestId: String? = null
)

class DashboardViewModel(
    private val dashboardDataFlow: Flow<DashboardData>,
    private val upcomingContestsFlow: Flow<List<Contest>>,
    private val settingsFlow: Flow<UserSettings>,
    private val syncAllAction: suspend (Boolean) -> Result<Unit>,
    autoSyncOnInit: Boolean = true
) : ViewModel() {

    constructor(repository: IceRepository) : this(
        dashboardDataFlow = repository.dashboardDataFlow,
        upcomingContestsFlow = repository.upcomingContestsFlow,
        settingsFlow = repository.settingsFlow,
        syncAllAction = { force -> repository.syncAll(force) },
        autoSyncOnInit = true
    )

    private val _selectedFilter = MutableStateFlow(PlatformFilter.ALL)
    private val _isRefreshing = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _selectedDayDate = MutableStateFlow<LocalDate?>(null)
    private val _selectedRatingHeatmapDate = MutableStateFlow<LocalDate?>(null)
    private val _selectedRatingPoint = MutableStateFlow<RatingPoint?>(null)
    private val _dismissedBannerContestId = MutableStateFlow<String?>(null)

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

    private val selectionBundleFlow = combine(
        _selectedDayDate,
        _selectedRatingHeatmapDate,
        _selectedRatingPoint,
        _dismissedBannerContestId
    ) { dayDate, heatmapDate, ratingPoint, dismissedBanner ->
        SelectionBundle(dayDate, heatmapDate, ratingPoint, dismissedBanner)
    }

    private val statusBundleFlow = combine(
        _selectedFilter,
        _isRefreshing,
        _errorMessage
    ) { filter, refreshing, error ->
        StatusBundle(filter, refreshing, error)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        dashboardDataFlow,
        upcomingContestsFlow,
        statusBundleFlow,
        selectionBundleFlow
    ) { data, contests, status, selections ->
        val hasCf = data.cfHandle.isNotBlank()
        val hasAc = data.acHandle.isNotBlank()
        val effectiveFilter = when {
            hasCf && !hasAc -> PlatformFilter.CODEFORCES
            !hasCf && hasAc -> PlatformFilter.ATCODER
            else -> status.selectedFilter
        }
        val bannerContest = findBannerContest(
            contests = contests,
            data = data,
            filter = effectiveFilter
        )
        val filteredPoint = selections.selectedRatingPoint?.takeIf { point ->
            when (effectiveFilter) {
                PlatformFilter.ALL -> true
                PlatformFilter.CODEFORCES -> point.platform == Platform.CODEFORCES
                PlatformFilter.ATCODER -> point.platform == Platform.ATCODER
            }
        }
        computeFilteredState(
            data = data,
            filter = effectiveFilter,
            isRefreshing = status.isRefreshing,
            errorMessage = status.errorMessage,
            selectedDayDate = selections.selectedDayDate,
            selectedRatingHeatmapDate = selections.selectedRatingHeatmapDate,
            selectedRatingPoint = filteredPoint,
            highlightedContest = bannerContest,
            dismissedBannerContestId = selections.dismissedBannerContestId
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DashboardUiState()
    )

    init {
        if (autoSyncOnInit) {
            viewModelScope.launch {
                val settings = settingsFlow.first()
                if (settings.syncMode == SyncMode.ON_APP_OPEN) {
                    val result = syncAllAction(false)
                    result.onFailure { error ->
                        _errorMessage.value = error.message ?: "Failed to sync data"
                    }
                }
            }
        }
    }

    fun selectFilter(filter: PlatformFilter) {
        _selectedFilter.value = filter
    }

    fun setFilter(filter: PlatformFilter) = selectFilter(filter)

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            try {
                val result = syncAllAction(true)
                result.onFailure { error ->
                    _errorMessage.value = error.message ?: "Refresh failed. Check your connection."
                }
            } catch (t: Throwable) {
                _errorMessage.value = t.message ?: "Refresh failed. Check your connection."
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun selectDay(day: ActivityDay?) {
        _selectedDayDate.value = if (day != null && _selectedDayDate.value == day.date) null else day?.date
    }

    fun selectRatingHeatmapDate(date: LocalDate?) {
        _selectedRatingHeatmapDate.value =
            if (date != null && _selectedRatingHeatmapDate.value == date) null else date
    }

    fun selectRatingPoint(point: RatingPoint?) {
        _selectedRatingPoint.value =
            if (point != null && _selectedRatingPoint.value == point) null else point
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun dismissContestBanner(contestId: String) {
        _dismissedBannerContestId.value = contestId
    }

    private fun findBannerContest(
        contests: List<Contest>,
        data: DashboardData,
        filter: PlatformFilter
    ): Contest? {
        val now = System.currentTimeMillis() / 1000L
        val horizon = now + 48L * 3600L
        val hasCf = data.cfHandle.isNotBlank()
        val hasAc = data.acHandle.isNotBlank()

        return contests
            .asSequence()
            .filter { contest ->
                when (filter) {
                    PlatformFilter.CODEFORCES -> contest.platform == Platform.CODEFORCES
                    PlatformFilter.ATCODER -> contest.platform == Platform.ATCODER
                    PlatformFilter.ALL -> {
                        (contest.platform == Platform.CODEFORCES && hasCf) ||
                            (contest.platform == Platform.ATCODER && hasAc)
                    }
                }
            }
            .filter { contest ->
                val isLive = contest.startTimeSeconds <= now && now < (contest.startTimeSeconds + contest.durationSeconds)
                val isUpcomingSoon = contest.startTimeSeconds in (now + 1L)..horizon
                isLive || isUpcomingSoon
            }
            .sortedBy { it.startTimeSeconds }
            .firstOrNull()
    }

    private fun computeFilteredState(
        data: DashboardData,
        filter: PlatformFilter,
        isRefreshing: Boolean,
        errorMessage: String?,
        selectedDayDate: LocalDate?,
        selectedRatingHeatmapDate: LocalDate?,
        selectedRatingPoint: RatingPoint?,
        highlightedContest: Contest?,
        dismissedBannerContestId: String?
    ): DashboardUiState {
        val ratingHistory = when (filter) {
            PlatformFilter.ALL -> data.ratingHistory
            PlatformFilter.CODEFORCES -> data.ratingHistory.filter { it.platform == Platform.CODEFORCES }
            PlatformFilter.ATCODER -> data.ratingHistory.filter { it.platform == Platform.ATCODER }
        }.sortedBy { it.timestampSeconds }

        val solvedProblems = when (filter) {
            PlatformFilter.ALL -> data.solvedProblems
            PlatformFilter.CODEFORCES -> data.solvedProblems.filter { it.platform == Platform.CODEFORCES }
            PlatformFilter.ATCODER -> data.solvedProblems.filter { it.platform == Platform.ATCODER }
        }

        val activityDays = if (filter == PlatformFilter.ALL && data.activityDays.isNotEmpty()) {
            data.activityDays
        } else {
            computeActivityDays(solvedProblems, ratingHistory)
        }

        val zone = ZoneId.systemDefault()
        val solvedByDate = solvedProblems.groupBy {
            Instant.ofEpochSecond(it.solvedAtSeconds).atZone(zone).toLocalDate()
        }
        val highestByDate = solvedProblems
            .filter { it.rating != null }
            .groupBy { Instant.ofEpochSecond(it.solvedAtSeconds).atZone(zone).toLocalDate() }
            .mapValues { (_, problems) -> problems.maxOf { it.rating!! } }

        val cfProblems = if (filter == PlatformFilter.ATCODER) emptyList()
        else solvedProblems.filter { it.platform == Platform.CODEFORCES }

        val acProblems = if (filter == PlatformFilter.CODEFORCES) emptyList()
        else solvedProblems.filter { it.platform == Platform.ATCODER }

        val cfBuckets = if (cfProblems.isEmpty()) emptyList() else buildCodeforcesBuckets(cfProblems)
        val acBuckets = if (acProblems.isEmpty()) emptyList() else buildAtCoderBuckets(acProblems)

        val totalSolved = when (filter) {
            PlatformFilter.ALL -> {
                val cfCount = data.cfProfile?.solvedCount ?: cfProblems.size
                val acCount = data.acProfile?.solvedCount ?: acProblems.size
                maxOf(cfCount + acCount, solvedProblems.size)
            }
            PlatformFilter.CODEFORCES -> data.cfProfile?.solvedCount ?: cfProblems.size
            PlatformFilter.ATCODER -> data.acProfile?.solvedCount ?: acProblems.size
        }

        val updatedSelectedDay = selectedDayDate?.let { date ->
            activityDays.find { it.date == date }
        }

        val nowDate = LocalDate.now(zone)
        val solvedThisMonthCount = solvedProblems.count { problem ->
            val date = Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
            date.year == nowDate.year && date.month == nowDate.month
        }
        val activeDaysCount = activityDays.count { it.solvedCount > 0 || it.participatedInContest }
        var maxStreakDays = 0
        var runningStreak = 0
        activityDays.forEach { day ->
            if (day.solvedCount > 0 || day.participatedInContest) {
                runningStreak++
                if (runningStreak > maxStreakDays) maxStreakDays = runningStreak
            } else {
                runningStreak = 0
            }
        }

        return DashboardUiState(
            selectedFilter = filter,
            isRefreshing = isRefreshing,
            errorMessage = errorMessage,
            dashboardData = data,
            selectedDay = updatedSelectedDay,
            selectedDayHighestRating = updatedSelectedDay?.let { highestByDate[it.date] },
            selectedRatingHeatmapDate = selectedRatingHeatmapDate,
            selectedRatingPoint = selectedRatingPoint,
            filteredRatingHistory = ratingHistory,
            filteredSolvedProblems = solvedProblems,
            filteredActivityDays = activityDays,
            highestRatingByDate = highestByDate,
            solvedProblemsByDate = solvedByDate,
            cfRatingBuckets = cfBuckets,
            acRatingBuckets = acBuckets,
            totalSolvedCount = totalSolved,
            solvedThisMonthCount = solvedThisMonthCount,
            activeDaysCount = activeDaysCount,
            maxStreakDays = maxStreakDays,
            ratedContestsCount = ratingHistory.size,
            highlightedContest = highlightedContest,
            dismissedBannerContestId = dismissedBannerContestId
        )
    }

    private fun computeActivityDays(
        solvedProblems: List<SolvedProblem>,
        ratingHistory: List<RatingPoint>
    ): List<ActivityDay> {
        val daysCount = 365
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDate = today.minusDays((daysCount - 1).toLong())

        val solvedByDay = solvedProblems.groupBy { problem ->
            Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
        }
        val contestDays = ratingHistory.map { point ->
            Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate()
        }.toSet()

        return (0 until daysCount).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val daySolved = solvedByDay[date].orEmpty()
            val participated = date in contestDays
            var weight = daySolved.sumOf { problem ->
                (1.0f + ((problem.rating ?: 800) / 800f)).toDouble()
            }.toFloat()
            if (participated) {
                weight += 3.0f
            }
            ActivityDay(
                date = date,
                solvedCount = daySolved.size,
                weightedScore = weight,
                participatedInContest = participated
            )
        }
    }

    private fun buildCodeforcesBuckets(problems: List<SolvedProblem>): List<RatingBucket> {
        val specs = listOf(
            Triple("800", 0, 999),
            Triple("1000", 1000, 1199),
            Triple("1200", 1200, 1399),
            Triple("1400", 1400, 1599),
            Triple("1600", 1600, 1799),
            Triple("1800", 1800, 1999),
            Triple("2000", 2000, 2199),
            Triple("2200", 2200, 2399),
            Triple("2400+", 2400, Int.MAX_VALUE)
        )
        return specs.map { (label, min, max) ->
            RatingBucket(
                label = label,
                minRating = min,
                maxRating = max,
                count = problems.count { p ->
                    val r = p.rating ?: return@count false
                    r in min..max
                }
            )
        }
    }

    private fun buildAtCoderBuckets(problems: List<SolvedProblem>): List<RatingBucket> {
        val specs = listOf(
            Triple("Gray", Int.MIN_VALUE, 399),
            Triple("Brown", 400, 799),
            Triple("Green", 800, 1199),
            Triple("Cyan", 1200, 1599),
            Triple("Blue", 1600, 1999),
            Triple("Yellow", 2000, 2399),
            Triple("Orange", 2400, 2799),
            Triple("Red", 2800, Int.MAX_VALUE)
        )
        return specs.map { (label, min, max) ->
            RatingBucket(
                label = label,
                minRating = min,
                maxRating = max,
                count = problems.count { p ->
                    val r = p.rating ?: return@count false
                    r in min..max
                }
            )
        }
    }

    private data class SelectionBundle(
        val selectedDayDate: LocalDate?,
        val selectedRatingHeatmapDate: LocalDate?,
        val selectedRatingPoint: RatingPoint?,
        val dismissedBannerContestId: String?
    )

    private data class StatusBundle(
        val selectedFilter: PlatformFilter,
        val isRefreshing: Boolean,
        val errorMessage: String?
    )

    class Factory(private val repository: IceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
                return DashboardViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

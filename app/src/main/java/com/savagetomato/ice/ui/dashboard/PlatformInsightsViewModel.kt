package com.savagetomato.ice.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.ui.practice.components.CommonCfTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

enum class InsightsTimeframe(
    val label: String,
    val comparisonLabel: String,
    val days: Int?
) {
    ONE_WEEK("1W", "1W", 7),
    ONE_MONTH("1M", "1M", 30),
    SIX_MONTHS("6M", "6M", 180),
    ONE_YEAR("1Y", "1Y", 365),
    ALL("All", "Overall", null)
}

data class TimeframeMetrics(
    val timeframe: InsightsTimeframe,
    val activeDays: Int,
    val windowDays: Int,
    val activePercent: Int,
    val solvedCount: Int,
    val avgPerWeek: Float,
    val ratedContests: Int,
    val netRatingDelta: Int
)

data class EstimatedPercentile(
    val topPercent: Double,
    val formattedLabel: String,
    val encouragement: String,
    val gaugeFraction: Float
)

data class DifficultyMasteryInsights(
    val averageRating: Int?,
    val medianRating: Int?,
    val highestProblem: SolvedProblem?,
    val highestProblemUrl: String?
)

data class ConsistencyInsights(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val mostProductiveDayOfWeek: String?,
    val mostProductiveDayCount: Int,
    val bestSingleDayCount: Int,
    val bestSingleDayDate: LocalDate?
)

data class ContestPerformanceInsights(
    val totalContests: Int,
    val bestRank: Int?,
    val bestRankContestName: String?,
    val biggestPositiveJump: Int?,
    val biggestJumpContestName: String?,
    val averageDelta: Float?
)

data class TagStat(
    val tag: String,
    val solvedCount: Int,
    val totalCatalogCount: Int
)

data class TagInsights(
    val isCatalogAvailable: Boolean,
    val strongestTags: List<TagStat>,
    val growthTags: List<TagStat>,
    val maxTagSolved: Int
)

data class PlatformTierProgress(
    val fraction: Float,
    val pointsRemaining: Int,
    val nextTierName: String,
    val isPeak: Boolean = false
)

data class PlatformInsightsUiState(
    val platform: Platform,
    val handle: String = "",
    val profileUrl: String = "",
    val rating: Int? = null,
    val maxRating: Int? = null,
    val rankName: String = "Unrated",
    val lastDelta: Int? = null,
    val tierProgress: PlatformTierProgress? = null,
    val selectedTimeframe: InsightsTimeframe = InsightsTimeframe.ONE_MONTH,
    val allTimeframeMetrics: Map<InsightsTimeframe, TimeframeMetrics> = emptyMap(),
    val estimatedPercentile: EstimatedPercentile? = null,
    val difficultyMastery: DifficultyMasteryInsights = DifficultyMasteryInsights(null, null, null, null),
    val consistency: ConsistencyInsights = ConsistencyInsights(0, 0, null, 0, 0, null),
    val contestPerformance: ContestPerformanceInsights = ContestPerformanceInsights(0, null, null, null, null, null),
    val tagInsights: TagInsights = TagInsights(false, emptyList(), emptyList(), 0),
    val isSyncingCatalog: Boolean = false
) {
    val selectedMetrics: TimeframeMetrics
        get() = allTimeframeMetrics[selectedTimeframe] ?: TimeframeMetrics(
            timeframe = selectedTimeframe,
            activeDays = 0,
            windowDays = selectedTimeframe.days ?: 1,
            activePercent = 0,
            solvedCount = 0,
            avgPerWeek = 0f,
            ratedContests = 0,
            netRatingDelta = 0
        )
}

object PlatformInsightsCalculator {

    private val cfAnchors: List<Pair<Int, Double>> = listOf(
        400 to 99.0,
        800 to 95.0,
        1000 to 84.0,
        1200 to 62.0,
        1400 to 38.0,
        1600 to 18.0,
        1900 to 5.0,
        2100 to 2.0,
        2300 to 0.8,
        2400 to 0.5,
        2600 to 0.15,
        3000 to 0.05
    )

    private val acAnchors: List<Pair<Int, Double>> = listOf(
        0 to 99.0,
        200 to 85.0,
        400 to 65.0,
        800 to 36.0,
        1200 to 17.0,
        1600 to 6.5,
        2000 to 2.2,
        2400 to 0.6,
        2800 to 0.15,
        3200 to 0.05
    )

    fun estimateGlobalPercentile(platform: Platform, rating: Int): EstimatedPercentile {
        val anchors = when (platform) {
            Platform.CODEFORCES -> cfAnchors
            Platform.ATCODER -> acAnchors
        }
        val topPercent = interpolateAnchors(anchors, rating).coerceIn(0.05, 99.5)
        val platformName = when (platform) {
            Platform.CODEFORCES -> "Codeforces"
            Platform.ATCODER -> "AtCoder"
        }

        val pctToken = when {
            topPercent >= 10.0 -> "${topPercent.roundToInt()}%"
            topPercent >= 1.0 -> {
                val rounded = (topPercent * 10.0).roundToInt() / 10.0
                if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else String.format(Locale.US, "%.1f%%", rounded)
            }
            else -> String.format(Locale.US, "%.2f%%", topPercent)
        }

        val formattedLabel = "Top ~$pctToken on $platformName"
        val beatPercent = (100.0 - topPercent).roundToInt().coerceIn(1, 99)
        val encouragement = when {
            topPercent <= 1.0 -> "Elite tier — ahead of ~$beatPercent% of rated competitors."
            topPercent <= 6.0 -> "Remarkable mastery — outperforming ~$beatPercent% of rated coders."
            topPercent <= 20.0 -> "Strong momentum — ahead of ~$beatPercent% of rated coders."
            topPercent <= 45.0 -> "Solid climb — beating ~$beatPercent% of rated participants."
            else -> "Building your foundation — every solved problem pushes your ceiling higher."
        }

        return EstimatedPercentile(
            topPercent = topPercent,
            formattedLabel = formattedLabel,
            encouragement = encouragement,
            gaugeFraction = ((100.0 - topPercent) / 100.0).toFloat().coerceIn(0.02f, 0.995f)
        )
    }

    private fun interpolateAnchors(anchors: List<Pair<Int, Double>>, rating: Int): Double {
        if (rating <= anchors.first().first) return anchors.first().second
        if (rating >= anchors.last().first) return anchors.last().second

        for (i in 0 until anchors.lastIndex) {
            val (r0, p0) = anchors[i]
            val (r1, p1) = anchors[i + 1]
            if (rating in r0..r1) {
                val t = (rating - r0).toDouble() / (r1 - r0).coerceAtLeast(1).toDouble()
                return p0 + t * (p1 - p0)
            }
        }
        return anchors.last().second
    }

    fun computeTierProgress(platform: Platform, rating: Int): PlatformTierProgress {
        val tiers = when (platform) {
            Platform.CODEFORCES -> listOf(
                0 to "Newbie",
                1200 to "Pupil",
                1400 to "Specialist",
                1600 to "Expert",
                1900 to "Cand. Master",
                2100 to "Master",
                2300 to "Int. Master",
                2400 to "Grandmaster",
                2600 to "Int. GM",
                3000 to "Legendary GM"
            )
            Platform.ATCODER -> listOf(
                0 to "Gray",
                400 to "Brown",
                800 to "Green",
                1200 to "Cyan",
                1600 to "Blue",
                2000 to "Yellow",
                2400 to "Orange",
                2800 to "Red"
            )
        }

        val nextIdx = tiers.indexOfFirst { it.first > rating }
        if (nextIdx <= 0) {
            return PlatformTierProgress(
                fraction = 1f,
                pointsRemaining = 0,
                nextTierName = tiers.last().second,
                isPeak = true
            )
        }
        val prevFloor = tiers[nextIdx - 1].first
        val (nextThreshold, nextName) = tiers[nextIdx]
        val span = (nextThreshold - prevFloor).coerceAtLeast(1)
        val fraction = ((rating - prevFloor).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val ptsLeft = (nextThreshold - rating).coerceAtLeast(1)
        return PlatformTierProgress(
            fraction = fraction,
            pointsRemaining = ptsLeft,
            nextTierName = nextName
        )
    }

    fun computeTimeframeMetrics(
        timeframe: InsightsTimeframe,
        solvedProblems: List<SolvedProblem>,
        ratingHistory: List<RatingPoint>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): TimeframeMetrics {
        val startDate = timeframe.days?.let { today.minusDays((it - 1).toLong()) }

        val solvedInWindow = solvedProblems.filter { problem ->
            val date = Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
            startDate == null || (!date.isBefore(startDate) && !date.isAfter(today))
        }
        val contestsInWindow = ratingHistory
            .filter { point ->
                val date = Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate()
                startDate == null || (!date.isBefore(startDate) && !date.isAfter(today))
            }
            .sortedBy { it.timestampSeconds }

        val activeDateSet = HashSet<LocalDate>()
        solvedInWindow.forEach { problem ->
            activeDateSet.add(Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate())
        }
        contestsInWindow.forEach { point ->
            activeDateSet.add(Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate())
        }

        val windowDays = if (timeframe.days != null) {
            timeframe.days
        } else {
            val earliestDate = activeDateSet.minOrNull()
            if (earliestDate != null) {
                (ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1).coerceAtLeast(1)
            } else {
                1
            }
        }

        val activeDays = activeDateSet.size
        val activePercent = ((activeDays * 100f) / windowDays.coerceAtLeast(1).toFloat())
            .roundToInt()
            .coerceIn(0, 100)

        val weeks = (windowDays.toFloat() / 7f).coerceAtLeast(1f)
        val avgPerWeek = solvedInWindow.size.toFloat() / weeks
        val netDelta = contestsInWindow.sumOf { it.newRating - it.oldRating }

        return TimeframeMetrics(
            timeframe = timeframe,
            activeDays = activeDays,
            windowDays = windowDays,
            activePercent = activePercent,
            solvedCount = solvedInWindow.size,
            avgPerWeek = avgPerWeek,
            ratedContests = contestsInWindow.size,
            netRatingDelta = netDelta
        )
    }

    fun computeDifficultyMastery(
        platform: Platform,
        solvedProblems: List<SolvedProblem>,
        catalogUrlById: Map<String, String> = emptyMap()
    ): DifficultyMasteryInsights {
        val rated = solvedProblems.mapNotNull { problem ->
            problem.rating?.let { problem to it }
        }
        if (rated.isEmpty()) {
            val fallbackHighest = solvedProblems.maxByOrNull { it.solvedAtSeconds }
            return DifficultyMasteryInsights(
                averageRating = null,
                medianRating = null,
                highestProblem = fallbackHighest,
                highestProblemUrl = fallbackHighest?.let {
                    catalogUrlById[it.id] ?: buildProblemUrl(platform, it.id)
                }
            )
        }

        val sortedRatings = rated.map { it.second }.sorted()
        val avg = sortedRatings.average().roundToInt()
        val mid = sortedRatings.size / 2
        val median = if (sortedRatings.size % 2 == 1) {
            sortedRatings[mid]
        } else {
            ((sortedRatings[mid - 1] + sortedRatings[mid]) / 2.0).roundToInt()
        }
        val highest = rated.maxByOrNull { it.second }?.first
        val url = highest?.let { catalogUrlById[it.id] ?: buildProblemUrl(platform, it.id) }

        return DifficultyMasteryInsights(
            averageRating = avg,
            medianRating = median,
            highestProblem = highest,
            highestProblemUrl = url
        )
    }

    fun computeConsistency(
        solvedProblems: List<SolvedProblem>,
        ratingHistory: List<RatingPoint>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): ConsistencyInsights {
        val solvedCountsByDate = HashMap<LocalDate, Int>()
        solvedProblems.forEach { problem ->
            val date = Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
            solvedCountsByDate[date] = (solvedCountsByDate[date] ?: 0) + 1
        }

        val activeDates = HashSet<LocalDate>(solvedCountsByDate.keys)
        ratingHistory.forEach { point ->
            activeDates.add(Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate())
        }

        if (activeDates.isEmpty()) {
            return ConsistencyInsights(0, 0, null, 0, 0, null)
        }

        // Current streak: consecutive active days ending today or yesterday
        var currentStreak = 0
        var cursor = if (today in activeDates) today else today.minusDays(1)
        while (cursor in activeDates) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        // Longest streak across all active dates
        val sortedDates = activeDates.sorted()
        var longestStreak = 1
        var running = 1
        for (i in 1 until sortedDates.size) {
            if (sortedDates[i] == sortedDates[i - 1].plusDays(1)) {
                running++
                if (running > longestStreak) longestStreak = running
            } else {
                running = 1
            }
        }

        // Most productive day of week (by solved count, falling back to active days)
        val dayOfWeekCounts = solvedCountsByDate.entries
            .groupBy { it.key.dayOfWeek }
            .mapValues { (_, entries) -> entries.sumOf { it.value } }
        val topDow = dayOfWeekCounts.maxByOrNull { it.value }
        val topDowName = topDow?.key?.getDisplayName(TextStyle.FULL, Locale.getDefault())

        // Best single day solve count
        val bestDayEntry = solvedCountsByDate.maxByOrNull { it.value }

        return ConsistencyInsights(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            mostProductiveDayOfWeek = topDowName,
            mostProductiveDayCount = topDow?.value ?: 0,
            bestSingleDayCount = bestDayEntry?.value ?: 0,
            bestSingleDayDate = bestDayEntry?.key
        )
    }

    fun computeContestPerformance(ratingHistory: List<RatingPoint>): ContestPerformanceInsights {
        if (ratingHistory.isEmpty()) {
            return ContestPerformanceInsights(0, null, null, null, null, null)
        }
        val bestRankPoint = ratingHistory.filter { it.rank > 0 }.minByOrNull { it.rank }
        val deltas = ratingHistory.map { it to (it.newRating - it.oldRating) }
        val biggestJump = deltas.filter { it.second > 0 }.maxByOrNull { it.second }
        val avgDelta = deltas.map { it.second }.average().toFloat()

        return ContestPerformanceInsights(
            totalContests = ratingHistory.size,
            bestRank = bestRankPoint?.rank,
            bestRankContestName = bestRankPoint?.contestName,
            biggestPositiveJump = biggestJump?.second,
            biggestJumpContestName = biggestJump?.first?.contestName,
            averageDelta = avgDelta
        )
    }

    fun computeTagInsights(practiceContests: List<PracticeContestRow>): TagInsights {
        val allProblems = practiceContests.flatMap { it.problems }
        if (allProblems.isEmpty()) {
            return TagInsights(
                isCatalogAvailable = false,
                strongestTags = emptyList(),
                growthTags = emptyList(),
                maxTagSolved = 0
            )
        }

        val totalByTag = HashMap<String, Int>()
        val solvedByTag = HashMap<String, Int>()

        allProblems.forEach { problem ->
            problem.tags.forEach { rawTag ->
                val tag = rawTag.trim()
                if (tag.isNotBlank() && !tag.startsWith("*")) {
                    totalByTag[tag] = (totalByTag[tag] ?: 0) + 1
                    if (problem.status == ProblemStatus.SOLVED) {
                        solvedByTag[tag] = (solvedByTag[tag] ?: 0) + 1
                    }
                }
            }
        }

        val strongest = solvedByTag.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(3)
            .map { (tag, solved) ->
                TagStat(
                    tag = tag,
                    solvedCount = solved,
                    totalCatalogCount = totalByTag[tag] ?: solved
                )
            }

        val strongestSet = strongest.map { it.tag }.toHashSet()
        val growthCandidates = CommonCfTags
            .filter { it !in strongestSet }
            .map { tag ->
                TagStat(
                    tag = tag,
                    solvedCount = solvedByTag[tag] ?: 0,
                    totalCatalogCount = totalByTag[tag] ?: 0
                )
            }
            .sortedWith(compareBy<TagStat> { it.solvedCount }.thenByDescending { it.totalCatalogCount })
            .take(3)

        val maxSolved = strongest.maxOfOrNull { it.solvedCount }?.coerceAtLeast(1) ?: 1

        return TagInsights(
            isCatalogAvailable = true,
            strongestTags = strongest,
            growthTags = growthCandidates,
            maxTagSolved = maxSolved
        )
    }

    fun buildProblemUrl(platform: Platform, problemId: String): String? {
        return when (platform) {
            Platform.CODEFORCES -> {
                val raw = problemId.removePrefix("cf_")
                val sep = raw.indexOf('_')
                if (sep <= 0 || sep >= raw.lastIndex) null
                else {
                    val contestId = raw.substring(0, sep)
                    val index = raw.substring(sep + 1)
                    "https://codeforces.com/contest/$contestId/problem/$index"
                }
            }
            Platform.ATCODER -> {
                val raw = problemId.removePrefix("ac_")
                val contestId = raw.substringBeforeLast('_', missingDelimiterValue = "")
                if (contestId.isBlank()) null
                else "https://atcoder.jp/contests/$contestId/tasks/$raw"
            }
        }
    }
}

class PlatformInsightsViewModel(
    private val platform: Platform,
    private val repository: IceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlatformInsightsUiState(platform = platform))
    val uiState: StateFlow<PlatformInsightsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val catalogFlow = if (platform == Platform.CODEFORCES) {
                repository.observePracticeContests(Platform.CODEFORCES)
            } else {
                flowOf(emptyList())
            }

            combine(
                repository.dashboardDataFlow,
                catalogFlow
            ) { data, practiceContests ->
                val profile = when (platform) {
                    Platform.CODEFORCES -> data.cfProfile
                    Platform.ATCODER -> data.acProfile
                }
                val handle = profile?.handle ?: when (platform) {
                    Platform.CODEFORCES -> data.cfHandle
                    Platform.ATCODER -> data.acHandle
                }
                val profileUrl = when (platform) {
                    Platform.CODEFORCES -> "https://codeforces.com/profile/$handle"
                    Platform.ATCODER -> "https://atcoder.jp/users/$handle"
                }
                val ratingHistory = data.ratingHistory
                    .filter { it.platform == platform }
                    .sortedBy { it.timestampSeconds }
                val solvedProblems = data.solvedProblems
                    .filter { it.platform == platform }

                val rating = profile?.rating
                val maxRating = profile?.maxRating
                val rankName = profile?.rank?.replaceFirstChar { it.uppercase() } ?: "Unrated"
                val lastDelta = ratingHistory.lastOrNull()?.let { it.newRating - it.oldRating }
                val tierProgress = rating?.let { PlatformInsightsCalculator.computeTierProgress(platform, it) }
                val estimatedPercentile = rating?.let {
                    PlatformInsightsCalculator.estimateGlobalPercentile(platform, it)
                }

                val today = LocalDate.now()
                val zone = ZoneId.systemDefault()
                val metricsMap = InsightsTimeframe.entries.associateWith { tf ->
                    PlatformInsightsCalculator.computeTimeframeMetrics(
                        timeframe = tf,
                        solvedProblems = solvedProblems,
                        ratingHistory = ratingHistory,
                        today = today,
                        zone = zone
                    )
                }

                val catalogUrlById = practiceContests
                    .asSequence()
                    .flatMap { it.problems.asSequence() }
                    .associate { it.id to it.url }

                val difficultyMastery = PlatformInsightsCalculator.computeDifficultyMastery(
                    platform = platform,
                    solvedProblems = solvedProblems,
                    catalogUrlById = catalogUrlById
                )
                val consistency = PlatformInsightsCalculator.computeConsistency(
                    solvedProblems = solvedProblems,
                    ratingHistory = ratingHistory,
                    today = today,
                    zone = zone
                )
                val contestPerf = PlatformInsightsCalculator.computeContestPerformance(ratingHistory)
                val tagInsights = if (platform == Platform.CODEFORCES) {
                    PlatformInsightsCalculator.computeTagInsights(practiceContests)
                } else {
                    TagInsights(false, emptyList(), emptyList(), 0)
                }

                ComputedInsights(
                    handle = handle,
                    profileUrl = profileUrl,
                    rating = rating,
                    maxRating = maxRating,
                    rankName = rankName,
                    lastDelta = lastDelta,
                    tierProgress = tierProgress,
                    allTimeframeMetrics = metricsMap,
                    estimatedPercentile = estimatedPercentile,
                    difficultyMastery = difficultyMastery,
                    consistency = consistency,
                    contestPerformance = contestPerf,
                    tagInsights = tagInsights
                )
            }
                .flowOn(Dispatchers.Default)
                .collect { computed ->
                    _uiState.update { current ->
                        current.copy(
                            handle = computed.handle,
                            profileUrl = computed.profileUrl,
                            rating = computed.rating,
                            maxRating = computed.maxRating,
                            rankName = computed.rankName,
                            lastDelta = computed.lastDelta,
                            tierProgress = computed.tierProgress,
                            allTimeframeMetrics = computed.allTimeframeMetrics,
                            estimatedPercentile = computed.estimatedPercentile,
                            difficultyMastery = computed.difficultyMastery,
                            consistency = computed.consistency,
                            contestPerformance = computed.contestPerformance,
                            tagInsights = computed.tagInsights
                        )
                    }
                }
        }
    }

    fun selectTimeframe(timeframe: InsightsTimeframe) {
        _uiState.update { it.copy(selectedTimeframe = timeframe) }
    }

    fun syncTagCatalog() {
        if (platform != Platform.CODEFORCES || _uiState.value.isSyncingCatalog) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCatalog = true) }
            repository.syncPracticeCatalog(Platform.CODEFORCES, force = false)
            _uiState.update { it.copy(isSyncingCatalog = false) }
        }
    }

    private data class ComputedInsights(
        val handle: String,
        val profileUrl: String,
        val rating: Int?,
        val maxRating: Int?,
        val rankName: String,
        val lastDelta: Int?,
        val tierProgress: PlatformTierProgress?,
        val allTimeframeMetrics: Map<InsightsTimeframe, TimeframeMetrics>,
        val estimatedPercentile: EstimatedPercentile?,
        val difficultyMastery: DifficultyMasteryInsights,
        val consistency: ConsistencyInsights,
        val contestPerformance: ContestPerformanceInsights,
        val tagInsights: TagInsights
    )

    class Factory(
        private val platform: Platform,
        private val repository: IceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PlatformInsightsViewModel::class.java)) {
                return PlatformInsightsViewModel(platform, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

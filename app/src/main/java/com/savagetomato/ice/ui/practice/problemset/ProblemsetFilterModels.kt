package com.savagetomato.ice.ui.practice.problemset

import androidx.compose.runtime.Immutable
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.PracticeSortOrder
import com.savagetomato.ice.domain.model.PracticeViewMode
import com.savagetomato.ice.ui.practice.PracticeFilterState

/**
 * Complete official 37-tag Codeforces problemset catalog.
 */
val ALL_CODEFORCES_TAGS: List<String> = listOf(
    "2-sat",
    "binary search",
    "bitmasks",
    "brute force",
    "chinese remainder theorem",
    "combinatorics",
    "constructive algorithms",
    "data structures",
    "dfs and similar",
    "divide and conquer",
    "dp",
    "dsu",
    "expression parsing",
    "fft",
    "flows",
    "games",
    "geometry",
    "graph matchings",
    "graphs",
    "greedy",
    "hashing",
    "implementation",
    "interactive",
    "math",
    "matrices",
    "meet-in-the-middle",
    "number theory",
    "probabilities",
    "schedules",
    "shortest paths",
    "sortings",
    "string suffix structures",
    "strings",
    "ternary search",
    "trees",
    "two pointers",
    "*special"
)

/**
 * Builds the full Codeforces tag catalog by unioning [ALL_CODEFORCES_TAGS] with every
 * distinct tag present in cached Room problems, sorted cleanly with `*special` at the end.
 */
fun buildCodeforcesTagCatalog(cachedTags: Collection<String>): List<String> {
    val merged = LinkedHashSet<String>(ALL_CODEFORCES_TAGS.size + cachedTags.size)
    merged.addAll(ALL_CODEFORCES_TAGS)
    cachedTags.forEach { raw ->
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty()) merged.add(trimmed)
    }
    return merged.sortedWith(compareBy<String> { it.startsWith("*") }.thenBy { it.lowercase() })
}

/**
 * Extracts distinct non-empty tags from cached [PracticeContestRow]s for a given platform.
 */
fun extractPlatformTags(contests: List<PracticeContestRow>, platform: Platform): List<String> {
    val rawTags = contests
        .asSequence()
        .filter { it.platform == platform }
        .flatMap { it.problems.asSequence() }
        .flatMap { it.tags.asSequence() }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    return when (platform) {
        Platform.CODEFORCES -> buildCodeforcesTagCatalog(rawTags)
        Platform.ATCODER -> rawTags.sortedBy { it.lowercase() }
    }
}

@Immutable
enum class AcContestTypeFilter(val label: String) {
    ABC("ABC"),
    ARC("ARC"),
    AGC("AGC"),
    AHC("AHC"),
    OTHER("Other");

    fun matches(contest: PracticeContestRow): Boolean {
        val idLower = contest.rawContestId.lowercase()
        val isAhc = idLower.startsWith("ahc") || contest.title.contains("Heuristic", ignoreCase = true)
        return when (this) {
            ABC -> contest.category == AcCategory.ABC.label || contest.category == AcCategory.ABC_LIKE.label
            ARC -> contest.category == AcCategory.ARC.label || contest.category == AcCategory.ARC_LIKE.label
            AGC -> contest.category == AcCategory.AGC.label || contest.category == AcCategory.AGC_LIKE.label
            AHC -> isAhc
            OTHER -> contest.category == AcCategory.OTHER.label && !isAhc
        }
    }
}

@Immutable
enum class AcDifficultyTier(
    val label: String,
    val minRating: Int,
    val maxRating: Int?
) {
    GRAY("Gray (<400)", 0, 399),
    BROWN("Brown (400–799)", 400, 799),
    GREEN("Green (800–1199)", 800, 1199),
    CYAN("Cyan (1200–1599)", 1200, 1599),
    BLUE("Blue (1600–1999)", 1600, 1999),
    YELLOW("Yellow (2000–2399)", 2000, 2399),
    ORANGE("Orange (2400–2799)", 2400, 2799),
    RED("Red (2800+)", 2800, null);

    fun matches(rating: Int?): Boolean {
        val r = rating ?: return false
        return r >= minRating && (maxRating == null || r <= maxRating)
    }
}

/**
 * Independent filter state for Codeforces (`C`).
 */
@Immutable
data class CfFilterState(
    val category: CfCategory = CfCategory.ALL,
    val hideSolved: Boolean = false,
    val hideCompletedContests: Boolean = false,
    val attemptedOnly: Boolean = false,
    val minRating: Int? = null,
    val maxRating: Int? = null,
    val selectedTags: Set<String> = emptySet(),
    val sortOrder: PracticeSortOrder = PracticeSortOrder.NEWEST_FIRST
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (hideSolved) count++
            if (hideCompletedContests) count++
            if (attemptedOnly) count++
            if (minRating != null || maxRating != null) count++
            if (selectedTags.isNotEmpty()) count++
            if (sortOrder != PracticeSortOrder.NEWEST_FIRST) count++
            return count
        }
}

/**
 * Independent filter state for AtCoder (`A`), completely decoupled from Codeforces tags & bounds.
 */
@Immutable
data class AcFilterState(
    val category: AcCategory = AcCategory.ABC,
    val hideSolved: Boolean = false,
    val hideCompletedContests: Boolean = false,
    val attemptedOnly: Boolean = false,
    val minRating: Int? = null,
    val maxRating: Int? = null,
    val selectedContestTypes: Set<AcContestTypeFilter> = emptySet(),
    val selectedDifficultyTiers: Set<AcDifficultyTier> = emptySet(),
    val selectedTags: Set<String> = emptySet(),
    val sortOrder: PracticeSortOrder = PracticeSortOrder.NEWEST_FIRST
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (hideSolved) count++
            if (hideCompletedContests) count++
            if (attemptedOnly) count++
            if (minRating != null || maxRating != null) count++
            if (selectedContestTypes.isNotEmpty()) count++
            if (selectedDifficultyTiers.isNotEmpty()) count++
            if (selectedTags.isNotEmpty()) count++
            if (sortOrder != PracticeSortOrder.NEWEST_FIRST) count++
            return count
        }

    fun matchesProblem(contest: PracticeContestRow, problem: PracticeProblem): Boolean {
        if (selectedContestTypes.isNotEmpty() && selectedContestTypes.none { it.matches(contest) }) {
            return false
        }
        if (selectedDifficultyTiers.isNotEmpty() && selectedDifficultyTiers.none { it.matches(problem.rating) }) {
            return false
        }
        if (selectedTags.isNotEmpty() && problem.tags.none { it in selectedTags }) {
            return false
        }
        return true
    }
}

/**
 * Holds completely independent filter states for Codeforces and AtCoder so switching
 * platforms never leaks or resets the other platform's filters, difficulty bounds, or tags.
 */
@Immutable
data class DecoupledProblemsetFilters(
    val activePlatform: Platform = Platform.CODEFORCES,
    val viewMode: PracticeViewMode = PracticeViewMode.TABLE,
    val showDifficulty: Boolean = true,
    val searchQuery: String = "",
    val cf: CfFilterState = CfFilterState(),
    val ac: AcFilterState = AcFilterState()
) {
    fun activeFilterCount(platform: Platform = activePlatform): Int = when (platform) {
        Platform.CODEFORCES -> cf.activeFilterCount
        Platform.ATCODER -> ac.activeFilterCount
    }

    fun resetFor(platform: Platform = activePlatform): DecoupledProblemsetFilters = when (platform) {
        Platform.CODEFORCES -> copy(cf = CfFilterState(category = cf.category))
        Platform.ATCODER -> copy(ac = AcFilterState(category = ac.category))
    }

    fun toLegacyFilterState(): PracticeFilterState = when (activePlatform) {
        Platform.CODEFORCES -> PracticeFilterState(
            platform = Platform.CODEFORCES,
            viewMode = viewMode,
            cfCategory = cf.category,
            acCategory = ac.category,
            searchQuery = searchQuery,
            showDifficulty = showDifficulty,
            hideSolved = cf.hideSolved,
            hideCompletedContests = cf.hideCompletedContests,
            attemptedOnly = cf.attemptedOnly,
            minRating = cf.minRating,
            maxRating = cf.maxRating,
            selectedTags = cf.selectedTags,
            sortOrder = cf.sortOrder
        )
        Platform.ATCODER -> PracticeFilterState(
            platform = Platform.ATCODER,
            viewMode = viewMode,
            cfCategory = cf.category,
            acCategory = ac.category,
            searchQuery = searchQuery,
            showDifficulty = showDifficulty,
            hideSolved = ac.hideSolved,
            hideCompletedContests = ac.hideCompletedContests,
            attemptedOnly = ac.attemptedOnly,
            minRating = ac.minRating,
            maxRating = ac.maxRating,
            selectedTags = ac.selectedTags,
            sortOrder = ac.sortOrder
        )
    }

    fun withLegacyFilterUpdate(legacy: PracticeFilterState): DecoupledProblemsetFilters {
        val base = copy(
            activePlatform = legacy.platform,
            viewMode = legacy.viewMode,
            showDifficulty = legacy.showDifficulty,
            searchQuery = legacy.searchQuery
        )
        return when (legacy.platform) {
            Platform.CODEFORCES -> base.copy(
                cf = cf.copy(
                    category = legacy.cfCategory,
                    hideSolved = legacy.hideSolved,
                    hideCompletedContests = legacy.hideCompletedContests,
                    attemptedOnly = legacy.attemptedOnly,
                    minRating = legacy.minRating,
                    maxRating = legacy.maxRating,
                    selectedTags = legacy.selectedTags,
                    sortOrder = legacy.sortOrder
                )
            )
            Platform.ATCODER -> base.copy(
                ac = ac.copy(
                    category = legacy.acCategory,
                    hideSolved = legacy.hideSolved,
                    hideCompletedContests = legacy.hideCompletedContests,
                    attemptedOnly = legacy.attemptedOnly,
                    minRating = legacy.minRating,
                    maxRating = legacy.maxRating,
                    selectedTags = legacy.selectedTags,
                    sortOrder = legacy.sortOrder
                )
            )
        }
    }
}

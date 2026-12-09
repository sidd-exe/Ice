package com.savagetomato.ice.ui.practice.training

import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.PracticeGeneratorPreferences
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.RevisitOrder
import com.savagetomato.ice.data.preferences.RevisitPreferences
import com.savagetomato.ice.domain.model.Platform
import kotlin.random.Random

/**
 * Full 37-tag Codeforces problemset tag catalog.
 */
val ALL_CF_TAGS: List<String> = listOf(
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

object PracticeQueueSelector {

    /**
     * Computes the effective difficulty bounds for a given [platform], honoring
     * [PracticeGeneratorPreferences.autoScaleToRating] when a cached user rating exists.
     */
    fun effectiveDifficultyBounds(
        platform: Platform,
        preferences: PracticeGeneratorPreferences,
        cfUserRating: Int?,
        acUserRating: Int?
    ): IntRange {
        val rawMin = minOf(preferences.minDifficulty, preferences.maxDifficulty)
        val rawMax = maxOf(preferences.minDifficulty, preferences.maxDifficulty)

        if (!preferences.autoScaleToRating) {
            return rawMin..rawMax
        }

        return when (platform) {
            Platform.CODEFORCES -> {
                if (cfUserRating != null) {
                    val low = (cfUserRating - 200).coerceIn(800, 3500)
                    val high = (cfUserRating + 300).coerceIn(low, 3500)
                    low..high
                } else {
                    rawMin..rawMax
                }
            }

            Platform.ATCODER -> {
                if (acUserRating != null) {
                    val low = (acUserRating - 200).coerceIn(0, 3200)
                    val high = (acUserRating + 300).coerceIn(low, 3200)
                    low..high
                } else {
                    rawMin..rawMax
                }
            }
        }
    }

    /**
     * Pure queue-selection algorithm: selects up to [count] random unsolved problems matching
     * [preferences], user ratings, and exclusions.
     */
    fun selectQueueProblems(
        candidates: List<CatalogProblemEntity>,
        solvedProblemIds: Set<String>,
        attemptedProblemIds: Set<String>,
        preferences: PracticeGeneratorPreferences,
        cfUserRating: Int?,
        acUserRating: Int?,
        count: Int = preferences.questionCount,
        excludedExistingProblemIds: Set<String> = emptySet(),
        random: Random = Random.Default
    ): List<CatalogProblemEntity> {
        val targetCount = count.coerceIn(0, 10)
        if (targetCount == 0 || candidates.isEmpty()) return emptyList()

        val allowedPlatforms = when (preferences.platformScope) {
            PracticePlatformScope.BOTH -> setOf(Platform.CODEFORCES.name, Platform.ATCODER.name)
            PracticePlatformScope.CF -> setOf(Platform.CODEFORCES.name)
            PracticePlatformScope.AC -> setOf(Platform.ATCODER.name)
        }

        val cfBounds = effectiveDifficultyBounds(
            platform = Platform.CODEFORCES,
            preferences = preferences,
            cfUserRating = cfUserRating,
            acUserRating = acUserRating
        )
        val acBounds = effectiveDifficultyBounds(
            platform = Platform.ATCODER,
            preferences = preferences,
            cfUserRating = cfUserRating,
            acUserRating = acUserRating
        )

        val includeTags = preferences.includedTags
        val excludeTags = preferences.excludedTags

        val eligible = candidates.filter { problem ->
            if (problem.platform !in allowedPlatforms) return@filter false
            if (problem.id in solvedProblemIds) return@filter false
            if (problem.id in excludedExistingProblemIds) return@filter false
            if (preferences.skipAttempted && problem.id in attemptedProblemIds) return@filter false

            val rating = problem.rating ?: return@filter false
            val bounds = if (problem.platform == Platform.CODEFORCES.name) cfBounds else acBounds
            if (rating !in bounds) return@filter false

            if (includeTags.isNotEmpty() || excludeTags.isNotEmpty()) {
                val tags = problem.tagsCsv
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (includeTags.isNotEmpty() && tags.none { it in includeTags }) {
                    return@filter false
                }
                if (excludeTags.isNotEmpty() && tags.any { it in excludeTags }) {
                    return@filter false
                }
            }

            true
        }

        if (eligible.isEmpty()) return emptyList()
        return eligible.shuffled(random).take(targetCount)
    }

    /**
     * Filters and orders active Revisit problems according to [preferences].
     */
    fun selectRevisitProblems(
        activeRevisit: List<RevisitProblemEntity>,
        preferences: RevisitPreferences,
        random: Random = Random.Default
    ): List<RevisitProblemEntity> {
        if (!preferences.showRevisitSection || activeRevisit.isEmpty()) return emptyList()

        val minD = minOf(preferences.revisitMinDifficulty, preferences.revisitMaxDifficulty)
        val maxD = maxOf(preferences.revisitMinDifficulty, preferences.revisitMaxDifficulty)

        val filtered = activeRevisit.filter { item ->
            !item.mastered && (item.difficulty == null || item.difficulty in minD..maxD)
        }

        val ordered = when (preferences.revisitOrder) {
            RevisitOrder.OLDEST -> filtered.sortedBy { it.addedAtMillis }
            RevisitOrder.HARDEST -> filtered.sortedWith(
                compareByDescending<RevisitProblemEntity> { it.difficulty ?: Int.MIN_VALUE }
                    .thenBy { it.addedAtMillis }
            )
            RevisitOrder.RANDOM -> filtered.shuffled(random)
        }

        return ordered.take(preferences.revisitCount.coerceIn(1, 10))
    }

    data class RefreshVerificationResult(
        val verifiedQueueItems: List<PracticeQueueEntity>,
        val verifiedLadderItems: List<PracticeQueueEntity>,
        val masteredRevisitItems: List<RevisitProblemEntity>
    ) {
        val totalVerifiedCount: Int
            get() = verifiedQueueItems.size + verifiedLadderItems.size + masteredRevisitItems.size
    }

    /**
     * Evaluates all pending Smart Mix queue items, Contest Ladder problems, and Revisit problems
     * against [solvedIds] to determine which items should be marked verified/mastered.
     */
    fun resolveQueueVerifications(
        unverifiedQueue: List<PracticeQueueEntity>,
        unverifiedLadderItems: List<PracticeQueueEntity>,
        activeRevisit: List<RevisitProblemEntity>,
        solvedIds: Set<String>,
        existingHistoryProblemIds: Set<String>,
        nowMillis: Long,
        forceFullCheck: Boolean
    ): RefreshVerificationResult {
        if (solvedIds.isEmpty()) {
            return RefreshVerificationResult(emptyList(), emptyList(), emptyList())
        }
        val queueMatches = unverifiedQueue.filter { !it.verified && it.problemId in solvedIds }
        val ladderMatches = unverifiedLadderItems.filter {
            !it.verified && it.problemId in solvedIds && it.problemId !in existingHistoryProblemIds
        }
        val revisitMatches = activeRevisit.filter { item ->
            val allowAge = forceFullCheck || (nowMillis - item.addedAtMillis > 5_000L)
            !item.mastered && item.problemId in solvedIds && allowAge
        }
        return RefreshVerificationResult(
            verifiedQueueItems = queueMatches,
            verifiedLadderItems = ladderMatches,
            masteredRevisitItems = revisitMatches
        )
    }
}

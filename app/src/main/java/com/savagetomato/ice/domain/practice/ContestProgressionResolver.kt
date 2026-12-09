package com.savagetomato.ice.domain.practice

import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestStartDirection
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy

data class ContestProgressionResult(
    val contest: CatalogContestEntity,
    val visibleProblems: List<CatalogProblemEntity>,
    val allContestProblemsCount: Int,
    val solvedInContestCount: Int,
    val nextContestId: String?
)

data class DailyLadderQueueResult(
    val primaryContest: ContestProgressionResult,
    val queueProblems: List<CatalogProblemEntity>
)

/**
 * Pure, deterministic resolver for sequential Contest-Order ("Contest Ladder") practice.
 */
object ContestProgressionResolver {

    fun orderedContestsForCategory(
        contests: List<CatalogContestEntity>,
        category: ContestLadderCategory,
        direction: ContestStartDirection
    ): List<CatalogContestEntity> {
        val matching = contests.filter {
            category.matchesCatalogContest(
                platformName = it.platform,
                catalogCategory = it.category,
                rawContestId = it.rawContestId,
                title = it.title
            )
        }
        return when (direction) {
            ContestStartDirection.NEWEST_TO_OLDEST -> matching.sortedByDescending { it.startTimeSeconds }
            ContestStartDirection.OLDEST_TO_NEWEST -> matching.sortedBy { it.startTimeSeconds }
        }
    }

    fun resolveActiveContest(
        contests: List<CatalogContestEntity>,
        problemsByContestId: Map<String, List<CatalogProblemEntity>>,
        category: ContestLadderCategory,
        cursor: ContestCategoryCursor,
        solvedProblemIds: Set<String>,
        participatedContestIds: Set<String>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy,
        hideSolvedProblems: Boolean = true
    ): ContestProgressionResult? {
        val ordered = orderedContestsForCategory(contests, category, cursor.direction)
        if (ordered.isEmpty()) return null

        val startIndex = cursor.currentContestId
            ?.let { targetId -> ordered.indexOfFirst { it.id == targetId || it.rawContestId == targetId } }
            ?.takeIf { it >= 0 }
            ?: 0

        for (idx in startIndex until ordered.size) {
            val contest = ordered[idx]
            val contestProblems = problemsByContestId[contest.id]
                .orEmpty()
                .sortedBy { it.problemIndex }
            if (contestProblems.isEmpty()) continue

            val solvedCount = contestProblems.count { it.id in solvedProblemIds }
            // Always skip fully-completed contests
            if (solvedCount >= contestProblems.size) continue

            val didParticipate = contest.id in participatedContestIds ||
                contest.rawContestId in participatedContestIds

            val visible: List<CatalogProblemEntity>? = if (didParticipate) {
                when (participatedPolicy) {
                    ParticipatedContestPolicy.SKIP_CONTEST -> null
                    ParticipatedContestPolicy.UNSOLVED_ONLY -> contestProblems.filter { it.id !in solvedProblemIds }
                    ParticipatedContestPolicy.SHOW_ALL -> contestProblems
                }
            } else if (solvedCount > 0) {
                when (partiallySolvedPolicy) {
                    PartiallySolvedContestPolicy.SKIP_CONTEST -> null
                    PartiallySolvedContestPolicy.UNSOLVED_ONLY ->
                        if (hideSolvedProblems) {
                            contestProblems.filter { it.id !in solvedProblemIds }
                        } else {
                            contestProblems
                        }
                    PartiallySolvedContestPolicy.SHOW_ALL -> contestProblems
                }
            } else {
                if (hideSolvedProblems) {
                    contestProblems.filter { it.id !in solvedProblemIds }
                } else {
                    contestProblems
                }
            }

            if (visible.isNullOrEmpty()) continue

            val nextContestId = findNextEligibleContestId(
                ordered = ordered,
                fromIndex = idx + 1,
                problemsByContestId = problemsByContestId,
                solvedProblemIds = solvedProblemIds,
                participatedContestIds = participatedContestIds,
                participatedPolicy = participatedPolicy,
                partiallySolvedPolicy = partiallySolvedPolicy,
                hideSolvedProblems = hideSolvedProblems
            )

            return ContestProgressionResult(
                contest = contest,
                visibleProblems = visible,
                allContestProblemsCount = contestProblems.size,
                solvedInContestCount = solvedCount,
                nextContestId = nextContestId
            )
        }
        return null
    }

    /**
     * Resolves up to [dailyTarget] problems starting from [cursor], seamlessly spilling over
     * into subsequent eligible contests if the active contest has fewer unsolved problems left.
     */
    fun resolveDailyLadderQueue(
        contests: List<CatalogContestEntity>,
        problemsByContestId: Map<String, List<CatalogProblemEntity>>,
        category: ContestLadderCategory,
        cursor: ContestCategoryCursor,
        solvedProblemIds: Set<String>,
        participatedContestIds: Set<String>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy,
        dailyTarget: Int
    ): DailyLadderQueueResult? {
        val targetCount = dailyTarget.coerceAtLeast(1)
        val primary = resolveActiveContest(
            contests = contests,
            problemsByContestId = problemsByContestId,
            category = category,
            cursor = cursor,
            solvedProblemIds = solvedProblemIds,
            participatedContestIds = participatedContestIds,
            participatedPolicy = participatedPolicy,
            partiallySolvedPolicy = partiallySolvedPolicy
        ) ?: return null

        val collected = ArrayList<CatalogProblemEntity>(targetCount)
        collected.addAll(primary.visibleProblems.take(targetCount))

        var nextId = primary.nextContestId
        while (collected.size < targetCount && nextId != null) {
            val nextResult = resolveActiveContest(
                contests = contests,
                problemsByContestId = problemsByContestId,
                category = category,
                cursor = cursor.copy(currentContestId = nextId),
                solvedProblemIds = solvedProblemIds,
                participatedContestIds = participatedContestIds,
                participatedPolicy = participatedPolicy,
                partiallySolvedPolicy = partiallySolvedPolicy
            ) ?: break

            val remaining = targetCount - collected.size
            collected.addAll(nextResult.visibleProblems.take(remaining))
            nextId = nextResult.nextContestId
        }

        return DailyLadderQueueResult(
            primaryContest = primary,
            queueProblems = collected
        )
    }

    private fun findNextEligibleContestId(
        ordered: List<CatalogContestEntity>,
        fromIndex: Int,
        problemsByContestId: Map<String, List<CatalogProblemEntity>>,
        solvedProblemIds: Set<String>,
        participatedContestIds: Set<String>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy,
        hideSolvedProblems: Boolean
    ): String? {
        for (idx in fromIndex until ordered.size) {
            val contest = ordered[idx]
            val contestProblems = problemsByContestId[contest.id].orEmpty()
            if (contestProblems.isEmpty()) continue

            val solvedCount = contestProblems.count { it.id in solvedProblemIds }
            if (solvedCount >= contestProblems.size) continue

            val didParticipate = contest.id in participatedContestIds ||
                contest.rawContestId in participatedContestIds

            val hasVisible = if (didParticipate) {
                when (participatedPolicy) {
                    ParticipatedContestPolicy.SKIP_CONTEST -> false
                    ParticipatedContestPolicy.UNSOLVED_ONLY -> contestProblems.any { it.id !in solvedProblemIds }
                    ParticipatedContestPolicy.SHOW_ALL -> true
                }
            } else if (solvedCount > 0) {
                when (partiallySolvedPolicy) {
                    PartiallySolvedContestPolicy.SKIP_CONTEST -> false
                    PartiallySolvedContestPolicy.UNSOLVED_ONLY ->
                        if (hideSolvedProblems) contestProblems.any { it.id !in solvedProblemIds } else true
                    PartiallySolvedContestPolicy.SHOW_ALL -> true
                }
            } else {
                if (hideSolvedProblems) contestProblems.any { it.id !in solvedProblemIds } else true
            }

            if (hasVisible) return contest.id
        }
        return null
    }
}

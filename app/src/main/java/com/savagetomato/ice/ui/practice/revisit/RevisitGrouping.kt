package com.savagetomato.ice.ui.practice.revisit

import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitAttemptFilter
import com.savagetomato.ice.data.preferences.RevisitGrouping
import com.savagetomato.ice.data.preferences.RevisitMastery
import com.savagetomato.ice.data.preferences.RevisitPlatform
import com.savagetomato.ice.data.preferences.RevisitSort
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.domain.model.ProblemStatus

internal fun RevisitProblemEntity.topics(): List<String> =
    tagsCsv.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()

internal fun revisitProblemStatus(
    problemId: String,
    solvedIds: Set<String>,
    attemptedIds: Set<String>,
): ProblemStatus = when {
    problemId in solvedIds -> ProblemStatus.SOLVED
    problemId in attemptedIds -> ProblemStatus.ATTEMPTED
    else -> ProblemStatus.UNSOLVED
}

internal data class RevisitSection(
    val key: String,
    val title: String,
    val label: String? = null,
    val platform: String? = null,
    val contestId: String? = null,
)

internal fun groupRevisitProblems(
    saved: List<RevisitProblemEntity>,
    contests: List<CatalogContestEntity>,
    options: RevisitViewOptions,
    solvedIds: Set<String> = emptySet(),
    attemptedIds: Set<String> = emptySet(),
): Map<RevisitSection, List<RevisitProblemEntity>> {
    val catalog = contests.associateBy { it.platform to it.rawContestId }
    val comparator = when (options.sort) {
        RevisitSort.RECENT -> compareByDescending<RevisitProblemEntity> { it.addedAtMillis }
        RevisitSort.DIFFICULTY -> compareBy<RevisitProblemEntity> { it.difficulty ?: Int.MAX_VALUE }
            .thenByDescending { it.addedAtMillis }
    }
    val matching = saved.filter { problem ->
        val matchesPlatform = options.platform == RevisitPlatform.ALL || problem.platform == options.platform.name
        val matchesMastery = when (options.mastery) {
            RevisitMastery.ALL -> true
            RevisitMastery.TO_REVISIT -> !problem.mastered
            RevisitMastery.MASTERED -> problem.mastered
        }
        val judgeStatus = revisitProblemStatus(problem.problemId, solvedIds, attemptedIds)
        val matchesAttempt = when (options.attemptFilter) {
            RevisitAttemptFilter.ALL -> true
            RevisitAttemptFilter.SOLVED -> judgeStatus == ProblemStatus.SOLVED
            RevisitAttemptFilter.ATTEMPTED -> judgeStatus == ProblemStatus.ATTEMPTED
            RevisitAttemptFilter.UNTRIED -> judgeStatus == ProblemStatus.UNSOLVED
        }
        val matchesTopics = options.topics.isEmpty() || problem.topics().any { it in options.topics }
        matchesPlatform && matchesMastery && matchesAttempt && matchesTopics
    }.sortedWith(comparator.thenBy { it.problemId })
    val sections = linkedMapOf<RevisitSection, MutableList<RevisitProblemEntity>>()
    matching.forEach { problem ->
        val keys = when (options.grouping) {
            RevisitGrouping.CONTEST -> {
                val rawId = problem.contestId.removePrefix("cf_").removePrefix("ac_")
                val number = rawId.ifBlank { "Unknown contest" }
                val title = catalog[problem.platform to rawId]?.title?.takeIf { it.isNotBlank() }
                val platform = platformLabel(problem.platform)
                listOf(RevisitSection(
                    key = "${problem.platform}:$rawId",
                    title = title ?: number,
                    label = if (title == null) platform else "$platform · $number",
                    platform = platform,
                    contestId = rawId.takeIf { it.isNotBlank() },
                ))
            }
            RevisitGrouping.RATING -> {
                val band = problem.difficulty?.let { Math.floorDiv(it, 200) * 200 }
                listOf(RevisitSection(band?.toString() ?: "unrated", band?.let { "$it – ${it + 199}" } ?: "Unrated"))
            }
            RevisitGrouping.TAG -> problem.topics().sorted().ifEmpty { listOf("Untagged") }
                .filter { options.topics.isEmpty() || it in options.topics }
                .map { RevisitSection(it, it) }
        }
        keys.forEach { sections.getOrPut(it) { mutableListOf() }.add(problem) }
    }
    return sections
}

internal fun platformLabel(platform: String) = when (platform) {
    "CODEFORCES" -> "Codeforces"
    "ATCODER" -> "AtCoder"
    else -> platform
}

internal fun pendingRevisitProblems(groups: Collection<List<RevisitProblemEntity>>): List<RevisitProblemEntity> =
    groups.asSequence().flatten().filter { !it.mastered && it.url.isNotBlank() }.distinctBy { it.problemId }.toList()

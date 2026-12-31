package com.savagetomato.ice.data.repository

import com.savagetomato.ice.data.remote.KenkooooContestDto
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto

internal fun atCoderContestSolvedCount(
    submissions: List<KenkooooSubmissionDto>,
    contests: List<KenkooooContestDto>
): Int {
    val windows = contests.asSequence()
        .filter { it.id.isNotBlank() && it.startEpochSecond > 0 && it.durationSecond > 0 }
        .associateBy { it.id }
    check(windows.isNotEmpty()) { "Missing AtCoder contest times" }
    val solved = HashSet<String>()
    for (submission in submissions) {
        if (submission.result != "AC" || submission.problemId.isBlank()) continue
        val contest = windows[submission.contestId] ?: continue
        if (submission.epochSecond - contest.startEpochSecond in 0L until contest.durationSecond) {
            solved.add(submission.problemId)
        }
    }
    return solved.size
}

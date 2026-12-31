package com.savagetomato.ice.data.repository

import com.savagetomato.ice.data.remote.KenkooooSubmissionDto

internal data class AtCoderHistory(
    val solved: List<KenkooooSubmissionDto>,
    val attempted: Set<String>
)

internal suspend fun fetchAtCoderHistory(
    fromSecond: Long = 0L,
    fetchBatch: suspend (Long) -> List<KenkooooSubmissionDto>
): AtCoderHistory {
    val attempted = mutableSetOf<String>()
    val solved = mutableMapOf<String, KenkooooSubmissionDto>()
    var cursor = fromSecond
    while (true) {
        val page = fetchBatch(cursor)
        for (submission in page) {
            if (submission.problemId.isBlank()) continue
            if (submission.result != "AC") {
                attempted.add(submission.problemId)
                continue
            }
            val previous = solved[submission.problemId]
            if (previous == null || submission.epochSecond < previous.epochSecond) {
                solved[submission.problemId] = submission
            }
        }
        if (page.size < 500) break
        // Repeat the final second so a page boundary cannot split simultaneous submissions.
        val next = page.maxOf { it.epochSecond }
        check(next > cursor) { "AtCoder submission history stopped advancing" }
        cursor = next
    }
    return AtCoderHistory(solved.values.sortedBy { it.epochSecond }, attempted - solved.keys)
}

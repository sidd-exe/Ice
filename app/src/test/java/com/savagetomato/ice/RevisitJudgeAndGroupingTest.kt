package com.savagetomato.ice

import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitAttemptFilter
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.ui.practice.revisit.groupRevisitProblems
import com.savagetomato.ice.ui.practice.revisit.revisitProblemStatus
import com.savagetomato.ice.ui.practice.training.PracticeTrainingViewModel
import com.savagetomato.ice.ui.practice.training.PracticeTrainingViewModel.JudgeProblemStatus
import com.savagetomato.ice.ui.practice.training.PracticeTrainingViewModel.JudgeSubmissionsSnapshot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RevisitJudgeAndGroupingTest {

    private fun revisitItem(id: String, addedAt: Long = 1_000L) = RevisitProblemEntity(
        problemId = id,
        platform = "CODEFORCES",
        contestId = "cf_1900",
        problemIndex = id.substringAfterLast('_'),
        title = "Problem $id",
        difficulty = 1500,
        tagsCsv = "dp,greedy",
        url = "https://codeforces.com/contest/1900/problem/A",
        addedAtMillis = addedAt,
    )

    @Test
    fun revisitProblemStatusClassifiesSolvedAttemptedAndUntried() {
        val solved = setOf("cf_1900_A")
        val attempted = setOf("cf_1900_A", "cf_1900_B")

        assertEquals(ProblemStatus.SOLVED, revisitProblemStatus("cf_1900_A", solved, attempted))
        assertEquals(ProblemStatus.ATTEMPTED, revisitProblemStatus("cf_1900_B", solved, attempted))
        assertEquals(ProblemStatus.UNSOLVED, revisitProblemStatus("cf_1900_C", solved, attempted))
    }

    @Test
    fun groupRevisitProblemsFiltersByJudgeAttemptStatus() {
        val items = listOf(
            revisitItem("cf_1900_A", addedAt = 3_000L),
            revisitItem("cf_1900_B", addedAt = 2_000L),
            revisitItem("cf_1900_C", addedAt = 1_000L),
        )
        val contests = listOf(
            CatalogContestEntity(
                id = "cf_1900",
                rawContestId = "1900",
                platform = "CODEFORCES",
                title = "Codeforces Round 900",
                startTimeSeconds = 1_700_000_000L,
                category = "DIV_2",
            )
        )
        val solved = setOf("cf_1900_A")
        val attempted = setOf("cf_1900_B")

        val onlySolved = groupRevisitProblems(
            saved = items,
            contests = contests,
            options = RevisitViewOptions(attemptFilter = RevisitAttemptFilter.SOLVED),
            solvedIds = solved,
            attemptedIds = attempted,
        ).values.flatten().map { it.problemId }
        assertEquals(listOf("cf_1900_A"), onlySolved)

        val onlyAttempted = groupRevisitProblems(
            saved = items,
            contests = contests,
            options = RevisitViewOptions(attemptFilter = RevisitAttemptFilter.ATTEMPTED),
            solvedIds = solved,
            attemptedIds = attempted,
        ).values.flatten().map { it.problemId }
        assertEquals(listOf("cf_1900_B"), onlyAttempted)

        val onlyUntried = groupRevisitProblems(
            saved = items,
            contests = contests,
            options = RevisitViewOptions(attemptFilter = RevisitAttemptFilter.UNTRIED),
            solvedIds = solved,
            attemptedIds = attempted,
        ).values.flatten().map { it.problemId }
        assertEquals(listOf("cf_1900_C"), onlyUntried)
    }

    @Test
    fun evaluateJudgeProblemStatusDetectsLiveOrCachedAttemptsAndSolves() {
        val live = JudgeSubmissionsSnapshot(
            solvedIds = setOf("cf_1_A"),
            attemptedIds = setOf("cf_1_B"),
        )
        val dbSolved = setOf("cf_2_C")
        val dbAttempted = setOf("cf_2_D")

        assertEquals(
            JudgeProblemStatus.SOLVED,
            PracticeTrainingViewModel.evaluateJudgeProblemStatus("cf_1_A", live, dbSolved, dbAttempted),
        )
        assertEquals(
            JudgeProblemStatus.SOLVED,
            PracticeTrainingViewModel.evaluateJudgeProblemStatus("cf_2_C", live, dbSolved, dbAttempted),
        )
        assertEquals(
            JudgeProblemStatus.ATTEMPTED,
            PracticeTrainingViewModel.evaluateJudgeProblemStatus("cf_1_B", live, dbSolved, dbAttempted),
        )
        assertEquals(
            JudgeProblemStatus.ATTEMPTED,
            PracticeTrainingViewModel.evaluateJudgeProblemStatus("cf_2_D", live, dbSolved, dbAttempted),
        )
        assertEquals(
            JudgeProblemStatus.UNTRIED,
            PracticeTrainingViewModel.evaluateJudgeProblemStatus("cf_9_Z", live, dbSolved, dbAttempted),
        )
    }

    @Test
    fun fetchRecentAcSubmissionsDistinguishesSolvedFromAttempted() = runBlocking {
        val snap = PracticeTrainingViewModel.fetchRecentAcSubmissionsFromBatches(
            fetchBatch = {
                listOf(
                    KenkooooSubmissionDto(1L, 100L, "abc350_a", "abc350", "WA"),
                    KenkooooSubmissionDto(2L, 110L, "abc350_a", "abc350", "AC"),
                    KenkooooSubmissionDto(3L, 120L, "abc350_b", "abc350", "TLE"),
                )
            },
            nowEpochSeconds = 200L,
        )

        assertEquals(setOf("ac_abc350_a"), snap.solvedIds)
        assertEquals(setOf("ac_abc350_b"), snap.attemptedIds)
        assertTrue("ac_abc350_a" !in snap.attemptedIds)
    }
}

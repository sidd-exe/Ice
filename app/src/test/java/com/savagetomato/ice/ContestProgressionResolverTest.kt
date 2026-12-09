package com.savagetomato.ice

import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestStartDirection
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.practice.ContestProgressionResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ContestProgressionResolverTest {

    private fun cfContest(rawId: String, startSeconds: Long, category: String = "Div. 2") =
        CatalogContestEntity(
            id = "cf_$rawId",
            rawContestId = rawId,
            platform = Platform.CODEFORCES.name,
            title = "Codeforces Round $rawId ($category)",
            startTimeSeconds = startSeconds,
            category = category
        )

    private fun acContest(rawId: String, startSeconds: Long, category: String = "ABC") =
        CatalogContestEntity(
            id = "ac_$rawId",
            rawContestId = rawId,
            platform = Platform.ATCODER.name,
            title = "AtCoder Beginner Contest $rawId",
            startTimeSeconds = startSeconds,
            category = category
        )

    private fun problem(contestId: String, rawContestId: String, index: String, platform: Platform = Platform.CODEFORCES) =
        CatalogProblemEntity(
            id = "${if (platform == Platform.CODEFORCES) "cf" else "ac"}_${rawContestId}_$index",
            platform = platform.name,
            contestId = contestId,
            rawContestId = rawContestId,
            problemIndex = index,
            title = "Problem ${rawIdLabel(rawContestId, index)}",
            rating = 1200,
            tagsCsv = "dp",
            url = "https://example.com/$rawContestId/$index"
        )

    private fun rawIdLabel(rawContestId: String, index: String) = "$rawContestId$index"

    @Test
    fun ordersByCategoryFromChosenStartInBothDirections() {
        val contests = listOf(
            cfContest("900", 1000L, "Div. 2"),
            cfContest("901", 2000L, "Div. 2"),
            cfContest("902", 3000L, "Div. 2"),
            cfContest("160", 2500L, "Educational"),
            acContest("abc350", 3500L, "ABC")
        )
        val problems = contests.associate { c ->
            val plat = Platform.valueOf(c.platform)
            c.id to listOf(
                problem(c.id, c.rawContestId, "A", plat),
                problem(c.id, c.rawContestId, "B", plat)
            )
        }

        val newestFirst = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor("cf_901", ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = emptySet(),
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertNotNull(newestFirst)
        assertEquals("cf_901", newestFirst!!.contest.id)
        assertEquals("cf_900", newestFirst.nextContestId)

        val oldestFirst = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor("cf_901", ContestStartDirection.OLDEST_TO_NEWEST),
            solvedProblemIds = emptySet(),
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertNotNull(oldestFirst)
        assertEquals("cf_901", oldestFirst!!.contest.id)
        assertEquals("cf_902", oldestFirst.nextContestId)

        val abcOnly = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.AC_ABC,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = emptySet(),
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertEquals("ac_abc350", abcOnly?.contest?.id)
    }

    @Test
    fun appliesParticipatedContestPolicyCorrectly() {
        val c1 = cfContest("950", 2000L, "Div. 2")
        val c2 = cfContest("949", 1000L, "Div. 2")
        val contests = listOf(c1, c2)
        val problems = mapOf(
            c1.id to listOf(problem(c1.id, "950", "A"), problem(c1.id, "950", "B")),
            c2.id to listOf(problem(c2.id, "949", "A"), problem(c2.id, "949", "B"))
        )
        val solved = setOf("cf_950_A")
        val participated = setOf("950")

        val skip = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = participated,
            participatedPolicy = ParticipatedContestPolicy.SKIP_CONTEST,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertEquals("cf_949", skip?.contest?.id)

        val unsolvedOnly = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = participated,
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertEquals("cf_950", unsolvedOnly?.contest?.id)
        assertEquals(listOf("cf_950_B"), unsolvedOnly?.visibleProblems?.map { it.id })

        val showAll = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = participated,
            participatedPolicy = ParticipatedContestPolicy.SHOW_ALL,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertEquals(listOf("cf_950_A", "cf_950_B"), showAll?.visibleProblems?.map { it.id })
    }

    @Test
    fun appliesPartiallySolvedContestPolicyCorrectly() {
        val c1 = cfContest("960", 2000L, "Div. 2")
        val c2 = cfContest("959", 1000L, "Div. 2")
        val contests = listOf(c1, c2)
        val problems = mapOf(
            c1.id to listOf(problem(c1.id, "960", "A"), problem(c1.id, "960", "B")),
            c2.id to listOf(problem(c2.id, "959", "A"), problem(c2.id, "959", "B"))
        )
        val solved = setOf("cf_960_A")

        val skipPartial = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.SKIP_CONTEST
        )
        assertEquals("cf_959", skipPartial?.contest?.id)

        val unsolvedOnly = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY
        )
        assertEquals("cf_960", unsolvedOnly?.contest?.id)
        assertEquals(listOf("cf_960_B"), unsolvedOnly?.visibleProblems?.map { it.id })

        val showAll = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = solved,
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.SHOW_ALL
        )
        assertEquals(listOf("cf_960_A", "cf_960_B"), showAll?.visibleProblems?.map { it.id })
    }

    @Test
    fun contestLadderReturnsAllQualifyingProblemsOfActiveContestWithoutCapping() {
        val c1 = cfContest("950", 2000L, "Div. 2")
        val c2 = cfContest("949", 1000L, "Div. 2")
        val contests = listOf(c1, c2)
        val c1Problems = listOf("A", "B", "C", "D", "E", "F").map { idx ->
            problem(c1.id, "950", idx)
        }
        val c2Problems = listOf("A", "B").map { idx -> problem(c2.id, "949", idx) }
        val problems = mapOf(c1.id to c1Problems, c2.id to c2Problems)

        // With hideSolvedProblems = true, 950A is excluded and all 5 remaining problems of 950 are returned
        val hideSolved = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = setOf("cf_950_A"),
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY,
            hideSolvedProblems = true
        )
        assertNotNull(hideSolved)
        assertEquals("cf_950", hideSolved!!.contest.id)
        assertEquals(
            listOf("cf_950_B", "cf_950_C", "cf_950_D", "cf_950_E", "cf_950_F"),
            hideSolved.visibleProblems.map { it.id }
        )

        // With hideSolvedProblems = false, all 6 problems of 950 are returned
        val showSolved = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problems,
            category = ContestLadderCategory.CF_DIV_2,
            cursor = ContestCategoryCursor(null, ContestStartDirection.NEWEST_TO_OLDEST),
            solvedProblemIds = setOf("cf_950_A"),
            participatedContestIds = emptySet(),
            participatedPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
            partiallySolvedPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY,
            hideSolvedProblems = false
        )
        assertNotNull(showSolved)
        assertEquals(6, showSolved!!.visibleProblems.size)
        assertEquals("Contest Ladder", PracticeSourceMode.CONTEST_ORDER.label)
        assertEquals("Smart Mix", PracticeSourceMode.RANDOM_UNSOLVED.label)
    }
}

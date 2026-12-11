package com.savagetomato.ice.data.preferences

import kotlinx.serialization.Serializable

enum class RevisitGrouping { CONTEST, RATING, TAG }
enum class RevisitPlatform { ALL, CODEFORCES, ATCODER }
enum class RevisitMastery { ALL, TO_REVISIT, MASTERED }
enum class RevisitAttemptFilter { ALL, SOLVED, ATTEMPTED, UNTRIED }
enum class RevisitSort { RECENT, DIFFICULTY }
enum class RevisitLayout { CARDS, LIST }

@Serializable
data class RevisitViewOptions(
    val grouping: RevisitGrouping = RevisitGrouping.CONTEST,
    val platform: RevisitPlatform = RevisitPlatform.ALL,
    val mastery: RevisitMastery = RevisitMastery.ALL,
    val attemptFilter: RevisitAttemptFilter = RevisitAttemptFilter.ALL,
    val sort: RevisitSort = RevisitSort.RECENT,
    val layout: RevisitLayout = RevisitLayout.CARDS,
    val topics: Set<String> = emptySet(),
)

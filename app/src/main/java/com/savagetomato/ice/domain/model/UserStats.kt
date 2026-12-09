package com.savagetomato.ice.domain.model

import java.time.LocalDate

data class PlatformProfile(
    val platform: Platform,
    val handle: String,
    val rating: Int? = null,
    val maxRating: Int? = null,
    val rank: String? = null,
    val avatarUrl: String? = null,
    val solvedCount: Int = 0
)

data class RatingPoint(
    val platform: Platform,
    val contestId: String,
    val contestName: String,
    val timestampSeconds: Long,
    val newRating: Int,
    val oldRating: Int,
    val rank: Int
)

data class SolvedProblem(
    val id: String,
    val platform: Platform,
    val problemName: String,
    val rating: Int? = null,
    val solvedAtSeconds: Long
)

data class ActivityDay(
    val date: LocalDate,
    val solvedCount: Int,
    val weightedScore: Float,
    val participatedInContest: Boolean
)

data class RatingBucket(
    val label: String,
    val minRating: Int,
    val maxRating: Int,
    val count: Int
)

data class DashboardData(
    val cfHandle: String = "",
    val acHandle: String = "",
    val cfProfile: PlatformProfile? = null,
    val acProfile: PlatformProfile? = null,
    val ratingHistory: List<RatingPoint> = emptyList(),
    val solvedProblems: List<SolvedProblem> = emptyList(),
    val activityDays: List<ActivityDay> = emptyList(),
    val lastSyncedMillis: Long? = null
)

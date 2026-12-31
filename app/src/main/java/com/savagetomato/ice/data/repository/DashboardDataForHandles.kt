package com.savagetomato.ice.data.repository

import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val ACTIVITY_DAYS_COUNT = 365

internal fun dashboardDataForHandles(
    cfHandle: String,
    acHandle: String,
    profiles: List<PlatformProfile>,
    ratingHistory: List<RatingPoint>,
    solvedProblems: List<SolvedProblem>,
    lastSyncedMillis: Long?
): DashboardData {
    val cfProfile = profiles.firstOrNull {
        cfHandle.isNotBlank() && it.platform == Platform.CODEFORCES && it.handle.equals(cfHandle, ignoreCase = true)
    }
    val acProfile = profiles.firstOrNull {
        acHandle.isNotBlank() && it.platform == Platform.ATCODER && it.handle.equals(acHandle, ignoreCase = true)
    }
    val syncedPlatforms = listOfNotNull(cfProfile?.platform, acProfile?.platform).toSet()
    val visibleHistory = ratingHistory.filter { it.platform in syncedPlatforms }
    val visibleProblems = solvedProblems.filter { it.platform in syncedPlatforms }
    return DashboardData(
        cfHandle = cfHandle,
        acHandle = acHandle,
        cfProfile = cfProfile,
        // Practice can record a solve before the next profile refresh.
        acProfile = acProfile?.copy(
            solvedCount = visibleProblems.count { it.platform == Platform.ATCODER }
        ),
        ratingHistory = visibleHistory,
        solvedProblems = visibleProblems,
        activityDays = computeActivityDays(visibleProblems, visibleHistory),
        lastSyncedMillis = lastSyncedMillis
    )
}

private fun computeActivityDays(
    solvedProblems: List<SolvedProblem>,
    ratingHistory: List<RatingPoint>
): List<ActivityDay> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val startDate = today.minusDays((ACTIVITY_DAYS_COUNT - 1).toLong())

    val solvedByDay = solvedProblems.groupBy { problem ->
        Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
    }
    val contestDays = ratingHistory.map { point ->
        Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate()
    }.toSet()

    return (0 until ACTIVITY_DAYS_COUNT).map { offset ->
        val date = startDate.plusDays(offset.toLong())
        val daySolved = solvedByDay[date].orEmpty()
        val participated = date in contestDays
        var weight = daySolved.sumOf { problem ->
            (1.0f + ((problem.rating ?: 800) / 800f)).toDouble()
        }.toFloat()
        if (participated) {
            weight += 3.0f
        }
        ActivityDay(
            date = date,
            solvedCount = daySolved.size,
            weightedScore = weight,
            participatedInContest = participated
        )
    }
}

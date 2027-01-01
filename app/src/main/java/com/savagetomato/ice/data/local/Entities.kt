package com.savagetomato.ice.data.local

import kotlin.math.exp
import kotlin.math.roundToInt
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val platform: String,
    val handle: String,
    val rating: Int?,
    val maxRating: Int?,
    val rank: String?,
    val avatarUrl: String?,
    val solvedCount: Int
) {
    fun toDomain(): PlatformProfile = PlatformProfile(
        platform = Platform.valueOf(platform),
        handle = handle,
        rating = rating,
        maxRating = maxRating,
        rank = rank,
        avatarUrl = avatarUrl,
        solvedCount = solvedCount
    )

    companion object {
        fun fromDomain(profile: PlatformProfile): ProfileEntity = ProfileEntity(
            platform = profile.platform.name,
            handle = profile.handle,
            rating = profile.rating,
            maxRating = profile.maxRating,
            rank = profile.rank,
            avatarUrl = profile.avatarUrl,
            solvedCount = profile.solvedCount
        )
    }
}

@Entity(tableName = "rating_points")
data class RatingPointEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val contestId: String,
    val contestName: String,
    val timestampSeconds: Long,
    val newRating: Int,
    val oldRating: Int,
    val rank: Int
) {
    fun toDomain(): RatingPoint = RatingPoint(
        platform = Platform.valueOf(platform),
        contestId = contestId,
        contestName = contestName,
        timestampSeconds = timestampSeconds,
        newRating = newRating,
        oldRating = oldRating,
        rank = rank
    )

    companion object {
        fun fromDomain(point: RatingPoint): RatingPointEntity = RatingPointEntity(
            id = "${point.platform.name}_${point.contestId}_${point.timestampSeconds}",
            platform = point.platform.name,
            contestId = point.contestId,
            contestName = point.contestName,
            timestampSeconds = point.timestampSeconds,
            newRating = point.newRating,
            oldRating = point.oldRating,
            rank = point.rank
        )
    }
}

// AtCoder Problems stores raw model estimates. Convert only when reading them.
internal fun normalizeAtCoderDifficulty(raw: Int?): Int? = when {
    raw == null || raw >= 400 -> raw
    else -> (400 * exp((raw - 400.0) / 400)).roundToInt()
}

private fun problemDifficulty(platform: String, rating: Int?): Int? =
    if (platform == Platform.ATCODER.name) normalizeAtCoderDifficulty(rating) else rating

internal val CatalogProblemEntity.problemDifficulty: Int?
    get() = problemDifficulty(platform, rating)

@Entity(tableName = "solved_problems")
data class SolvedProblemEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val problemName: String,
    val rating: Int?,
    val solvedAtSeconds: Long
) {
    fun toDomain(): SolvedProblem = SolvedProblem(
        id = id,
        platform = Platform.valueOf(platform),
        problemName = problemName,
        rating = problemDifficulty(platform, rating),
        solvedAtSeconds = solvedAtSeconds
    )

    companion object {
        fun fromDomain(problem: SolvedProblem): SolvedProblemEntity = SolvedProblemEntity(
            id = problem.id,
            platform = problem.platform.name,
            problemName = problem.problemName,
            rating = problem.rating,
            solvedAtSeconds = problem.solvedAtSeconds
        )
    }
}

@Entity(tableName = "contests")
data class ContestEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val name: String,
    val startTimeSeconds: Long,
    val durationSeconds: Long,
    val registerUrl: String,
    val ratedRange: String?,
    val isReminderScheduled: Boolean
) {
    fun toDomain(): Contest = Contest(
        id = id,
        platform = Platform.valueOf(platform),
        name = name,
        startTimeSeconds = startTimeSeconds,
        durationSeconds = durationSeconds,
        registerUrl = registerUrl,
        ratedRange = ratedRange,
        isReminderScheduled = isReminderScheduled
    )

    companion object {
        fun fromDomain(contest: Contest): ContestEntity = ContestEntity(
            id = contest.id,
            platform = contest.platform.name,
            name = contest.name,
            startTimeSeconds = contest.startTimeSeconds,
            durationSeconds = contest.durationSeconds,
            registerUrl = contest.registerUrl,
            ratedRange = contest.ratedRange,
            isReminderScheduled = contest.isReminderScheduled
        )
    }
}

@Entity(tableName = "contest_reminders")
data class ContestReminderEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val name: String,
    val startTimeSeconds: Long,
    val registerUrl: String
) {
    fun toDomain(): Contest = Contest(
        id, Platform.valueOf(platform), name, startTimeSeconds,
        durationSeconds = 0L, registerUrl = registerUrl, isReminderScheduled = true
    )
}

@Entity(tableName = "problem_difficulties")
data class ProblemDifficultyEntity(
    @PrimaryKey val problemId: String,
    val difficulty: Int?
)

@Entity(
    tableName = "catalog_contests",
    indices = [Index(value = ["platform"])]
)
data class CatalogContestEntity(
    @PrimaryKey val id: String,
    val rawContestId: String,
    val platform: String,
    val title: String,
    val startTimeSeconds: Long,
    val category: String
)

@Entity(
    tableName = "catalog_problems",
    indices = [Index(value = ["platform"]), Index(value = ["contestId"])]
)
data class CatalogProblemEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val contestId: String,
    val rawContestId: String,
    val problemIndex: String,
    val title: String,
    val rating: Int?,
    val tagsCsv: String,
    val url: String
)

@Entity(
    tableName = "attempted_problems",
    indices = [Index(value = ["platform"])]
)
data class AttemptedProblemEntity(
    @PrimaryKey val id: String,
    val platform: String
)

@Entity(
    tableName = "practice_queue",
    indices = [Index(value = ["assignedDate"]), Index(value = ["platform"])]
)
data class PracticeQueueEntity(
    @PrimaryKey val id: String,
    val assignedDate: String,
    val platform: String,
    val problemId: String,
    val contestId: String,
    val problemIndex: String,
    val title: String,
    val difficulty: Int?,
    val tagsCsv: String,
    val url: String,
    val verified: Boolean = false,
    val verifiedAtMillis: Long? = null,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "practice_history",
    indices = [Index(value = ["completedDate"]), Index(value = ["platform"]), Index(value = ["source"])]
)
data class PracticeHistoryEntity(
    @PrimaryKey val id: String,
    val problemId: String,
    val platform: String,
    val title: String,
    val difficulty: Int?,
    val tagsCsv: String,
    val url: String,
    val source: String,
    val completedAtMillis: Long,
    val completedDate: String
)

@Entity(
    tableName = "revisit_problems",
    indices = [Index(value = ["platform"]), Index(value = ["mastered"])]
)
data class RevisitProblemEntity(
    @PrimaryKey val problemId: String,
    val platform: String,
    val contestId: String,
    val problemIndex: String,
    val title: String,
    val difficulty: Int?,
    val tagsCsv: String,
    val url: String,
    val addedAtMillis: Long,
    val mastered: Boolean = false,
    val masteredAtMillis: Long? = null
)

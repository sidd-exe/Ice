package com.savagetomato.ice.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT rating FROM profiles WHERE platform = :platform AND handle = :handle COLLATE NOCASE")
    suspend fun getRating(platform: String, handle: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM profiles")
    suspend fun deleteAll()
}

@Dao
interface RatingPointDao {
    @Query("SELECT * FROM rating_points ORDER BY timestampSeconds ASC")
    fun observeAll(): Flow<List<RatingPointEntity>>

    @Query("SELECT * FROM rating_points ORDER BY timestampSeconds ASC")
    suspend fun getAll(): List<RatingPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<RatingPointEntity>)

    @Query("DELETE FROM rating_points WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM rating_points")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceForPlatform(platform: String, points: List<RatingPointEntity>) {
        deleteByPlatform(platform)
        if (points.isNotEmpty()) {
            insertAll(points)
        }
    }
}

@Dao
interface SolvedProblemDao {
    @Query("SELECT * FROM solved_problems ORDER BY solvedAtSeconds DESC")
    fun observeAll(): Flow<List<SolvedProblemEntity>>

    @Query("SELECT * FROM solved_problems WHERE platform = :platform ORDER BY solvedAtSeconds DESC")
    fun observeByPlatform(platform: String): Flow<List<SolvedProblemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(problems: List<SolvedProblemEntity>)

    @Query("DELETE FROM solved_problems WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM solved_problems")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceForPlatform(platform: String, problems: List<SolvedProblemEntity>) {
        deleteByPlatform(platform)
        if (problems.isNotEmpty()) {
            insertAll(problems)
        }
    }
}

@Dao
interface ContestDao {
    @Query("SELECT * FROM contests ORDER BY startTimeSeconds ASC")
    fun observeAll(): Flow<List<ContestEntity>>

    @Query("SELECT * FROM contests")
    suspend fun getAll(): List<ContestEntity>

    @Query("SELECT * FROM contests WHERE id = :contestId")
    suspend fun getById(contestId: String): ContestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contests: List<ContestEntity>)

    @Query("UPDATE contests SET isReminderScheduled = :scheduled WHERE id = :contestId")
    suspend fun updateReminderScheduled(contestId: String, scheduled: Boolean)

    @Query("SELECT * FROM contest_reminders WHERE id = :contestId")
    suspend fun getReminder(contestId: String): ContestReminderEntity?

    @Query("SELECT * FROM contest_reminders WHERE startTimeSeconds >= :cutoffSeconds")
    suspend fun getRecentAndUpcomingReminders(cutoffSeconds: Long): List<ContestReminderEntity>

    @Query("DELETE FROM contest_reminders WHERE id = :contestId")
    suspend fun deleteReminder(contestId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReminder(reminder: ContestReminderEntity)

    @Query("DELETE FROM contest_reminders WHERE startTimeSeconds < :cutoffSeconds")
    suspend fun pruneReminders(cutoffSeconds: Long)

    @Query("""
        INSERT OR REPLACE INTO contest_reminders (id, platform, name, startTimeSeconds, registerUrl)
        SELECT id, platform, name, startTimeSeconds, registerUrl FROM contests WHERE isReminderScheduled = 1
    """)
    suspend fun saveReminderSnapshots()

    @Query("UPDATE contests SET isReminderScheduled = 1 WHERE id IN (SELECT id FROM contest_reminders)")
    suspend fun restoreReminderFlags()

    @Transaction
    suspend fun setReminder(contest: ContestEntity, scheduled: Boolean) {
        if (scheduled) {
            val latest = getById(contest.id) ?: contest
            saveReminder(ContestReminderEntity(
                latest.id, latest.platform, latest.name, latest.startTimeSeconds, latest.registerUrl
            ))
        } else {
            deleteReminder(contest.id)
        }
        updateReminderScheduled(contest.id, scheduled)
    }

    @Query("DELETE FROM contests")
    suspend fun deleteAll()

    @Transaction
    suspend fun replacePreservingReminders(contests: List<ContestEntity>, nowSeconds: Long) {
        deleteAll()
        // Network input can include old cache rows for a platform whose fetch failed.
        insertAll(contests.map { it.copy(isReminderScheduled = false) })
        restoreReminderFlags()
        saveReminderSnapshots()
        pruneReminders(nowSeconds - 30 * 60L)
    }
}

@Dao
interface ProblemDifficultyDao {
    @Query("SELECT * FROM problem_difficulties")
    suspend fun getAll(): List<ProblemDifficultyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProblemDifficultyEntity>)

    @Query("DELETE FROM problem_difficulties")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<ProblemDifficultyEntity>) {
        deleteAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

@Dao
interface CatalogContestDao {
    @Query("SELECT * FROM catalog_contests WHERE platform = :platform ORDER BY startTimeSeconds DESC")
    fun observeByPlatform(platform: String): Flow<List<CatalogContestEntity>>

    @Query("SELECT * FROM catalog_contests ORDER BY startTimeSeconds DESC")
    fun observeAll(): Flow<List<CatalogContestEntity>>

    @Query("SELECT * FROM catalog_contests ORDER BY startTimeSeconds DESC")
    suspend fun getAll(): List<CatalogContestEntity>

    @Query("SELECT COUNT(*) FROM catalog_contests WHERE platform = :platform")
    suspend fun countByPlatform(platform: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contests: List<CatalogContestEntity>)

    @Query("DELETE FROM catalog_contests WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM catalog_contests")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceForPlatform(platform: String, contests: List<CatalogContestEntity>) {
        deleteByPlatform(platform)
        if (contests.isNotEmpty()) {
            insertAll(contests)
        }
    }
}

@Dao
interface CatalogProblemDao {
    @Query("SELECT rating FROM catalog_problems WHERE id = :problemId")
    suspend fun rawRating(problemId: String): Int?

    @Query("SELECT * FROM catalog_problems WHERE platform = :platform")
    fun observeByPlatform(platform: String): Flow<List<CatalogProblemEntity>>

    @Query("SELECT * FROM catalog_problems")
    fun observeAll(): Flow<List<CatalogProblemEntity>>

    @Query("SELECT * FROM catalog_problems")
    suspend fun getAll(): List<CatalogProblemEntity>

    @Query("SELECT COUNT(*) FROM catalog_problems WHERE platform = :platform")
    suspend fun countByPlatform(platform: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(problems: List<CatalogProblemEntity>)

    @Query("DELETE FROM catalog_problems WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM catalog_problems")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceForPlatform(platform: String, problems: List<CatalogProblemEntity>) {
        deleteByPlatform(platform)
        if (problems.isNotEmpty()) {
            problems.chunked(500).forEach { chunk ->
                insertAll(chunk)
            }
        }
    }
}

@Dao
interface AttemptedProblemDao {
    @Query("SELECT * FROM attempted_problems")
    fun observeAll(): Flow<List<AttemptedProblemEntity>>

    @Query("SELECT * FROM attempted_problems WHERE platform = :platform")
    fun observeByPlatform(platform: String): Flow<List<AttemptedProblemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AttemptedProblemEntity>)

    @Query("DELETE FROM attempted_problems WHERE platform = :platform")
    suspend fun deleteByPlatform(platform: String)

    @Query("DELETE FROM attempted_problems")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceForPlatform(platform: String, items: List<AttemptedProblemEntity>) {
        deleteByPlatform(platform)
        if (items.isNotEmpty()) {
            items.chunked(500).forEach { chunk ->
                insertAll(chunk)
            }
        }
    }
}

@Dao
interface PracticeQueueDao {
    @Query("SELECT * FROM practice_queue WHERE assignedDate = :date ORDER BY orderIndex ASC")
    fun observeByDate(date: String): Flow<List<PracticeQueueEntity>>

    @Query("SELECT * FROM practice_queue WHERE assignedDate = :date ORDER BY orderIndex ASC")
    suspend fun getByDate(date: String): List<PracticeQueueEntity>

    @Query("SELECT * FROM practice_queue WHERE verified = 0 ORDER BY orderIndex ASC")
    suspend fun getAllUnverified(): List<PracticeQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PracticeQueueEntity>)

    @Query("UPDATE practice_queue SET verified = :verified, verifiedAtMillis = :verifiedAtMillis WHERE id = :id")
    suspend fun updateVerified(id: String, verified: Boolean, verifiedAtMillis: Long?)

    @Query("UPDATE practice_queue SET verified = 1, verifiedAtMillis = :verifiedAtMillis WHERE problemId = :problemId AND verified = 0")
    suspend fun markVerifiedByProblemId(problemId: String, verifiedAtMillis: Long)

    @Query("DELETE FROM practice_queue WHERE assignedDate = :date AND verified = 0")
    suspend fun deleteUnverifiedByDate(date: String)

    @Query("DELETE FROM practice_queue WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM practice_queue WHERE assignedDate = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM practice_queue WHERE assignedDate < :beforeDate")
    suspend fun deleteBeforeDate(beforeDate: String)
}

@Dao
interface PracticeHistoryDao {
    @Query("SELECT * FROM practice_history ORDER BY completedAtMillis DESC")
    fun observeAll(): Flow<List<PracticeHistoryEntity>>

    @Query("SELECT * FROM practice_history ORDER BY completedAtMillis DESC")
    suspend fun getAll(): List<PracticeHistoryEntity>

    @Query("SELECT COUNT(*) FROM practice_history WHERE completedDate = :date")
    suspend fun countByDate(date: String): Int

    @Query("SELECT DISTINCT completedDate FROM practice_history")
    suspend fun getCompletedDates(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PracticeHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PracticeHistoryEntity>)

    @Query("DELETE FROM practice_history")
    suspend fun deleteAll()
}

@Dao
interface RevisitProblemDao {
    @Query("SELECT * FROM revisit_problems ORDER BY addedAtMillis ASC")
    fun observeAll(): Flow<List<RevisitProblemEntity>>

    @Query("SELECT * FROM revisit_problems WHERE mastered = 0 ORDER BY addedAtMillis ASC")
    fun observeActive(): Flow<List<RevisitProblemEntity>>

    @Query("SELECT * FROM revisit_problems WHERE mastered = 0 AND masteredAtMillis IS NULL ORDER BY addedAtMillis ASC")
    suspend fun getPendingVerification(): List<RevisitProblemEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM revisit_problems WHERE problemId = :problemId)")
    fun observeExists(problemId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM revisit_problems WHERE problemId = :problemId)")
    suspend fun exists(problemId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RevisitProblemEntity)

    @Query("UPDATE revisit_problems SET mastered = :mastered, masteredAtMillis = :masteredAtMillis WHERE problemId = :problemId")
    suspend fun updateMastered(problemId: String, mastered: Boolean, masteredAtMillis: Long?)

    // A timestamp on an unmastered bookmark records a manual override of automatic verification.
    @Query("""
        UPDATE revisit_problems
        SET mastered = NOT mastered, masteredAtMillis = :changedAtMillis
        WHERE problemId = :problemId
    """)
    suspend fun toggleMastered(problemId: String, changedAtMillis: Long)

    @Query("""
        UPDATE revisit_problems SET mastered = 1, masteredAtMillis = :now
        WHERE problemId = :problemId AND mastered = 0 AND masteredAtMillis IS NULL
    """)
    suspend fun markAutomaticallyMastered(problemId: String, now: Long): Int

    @Query("SELECT * FROM revisit_problems WHERE problemId = :problemId")
    suspend fun getById(problemId: String): RevisitProblemEntity?

    @Transaction
    suspend fun removeForUndo(problemId: String): RevisitProblemEntity? {
        val item = getById(problemId) ?: return null
        deleteByProblemId(problemId)
        return item
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreIfMissing(item: RevisitProblemEntity)

    @Query("DELETE FROM revisit_problems WHERE problemId = :problemId")
    suspend fun deleteByProblemId(problemId: String)

    @Query("DELETE FROM revisit_problems")
    suspend fun deleteAll()
}

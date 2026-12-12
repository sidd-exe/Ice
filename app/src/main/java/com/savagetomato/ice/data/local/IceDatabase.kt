package com.savagetomato.ice.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `contest_reminders` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `platform` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `startTimeSeconds` INTEGER NOT NULL,
                `registerUrl` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO contest_reminders (id, platform, name, startTimeSeconds, registerUrl)
            SELECT id, platform, name, startTimeSeconds, registerUrl FROM contests
            WHERE isReminderScheduled = 1
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        ProfileEntity::class,
        RatingPointEntity::class,
        SolvedProblemEntity::class,
        ContestEntity::class,
        ContestReminderEntity::class,
        ProblemDifficultyEntity::class,
        CatalogContestEntity::class,
        CatalogProblemEntity::class,
        AttemptedProblemEntity::class,
        PracticeQueueEntity::class,
        PracticeHistoryEntity::class,
        RevisitProblemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IceDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun ratingPointDao(): RatingPointDao
    abstract fun solvedProblemDao(): SolvedProblemDao
    abstract fun contestDao(): ContestDao
    abstract fun problemDifficultyDao(): ProblemDifficultyDao
    abstract fun catalogContestDao(): CatalogContestDao
    abstract fun catalogProblemDao(): CatalogProblemDao
    abstract fun attemptedProblemDao(): AttemptedProblemDao
    abstract fun practiceQueueDao(): PracticeQueueDao
    abstract fun practiceHistoryDao(): PracticeHistoryDao
    abstract fun revisitProblemDao(): RevisitProblemDao
}

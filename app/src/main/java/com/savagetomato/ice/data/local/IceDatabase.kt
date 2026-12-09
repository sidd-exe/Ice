package com.savagetomato.ice.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        RatingPointEntity::class,
        SolvedProblemEntity::class,
        ContestEntity::class,
        ProblemDifficultyEntity::class,
        CatalogContestEntity::class,
        CatalogProblemEntity::class,
        AttemptedProblemEntity::class,
        PracticeQueueEntity::class,
        PracticeHistoryEntity::class,
        RevisitProblemEntity::class
    ],
    version = 1,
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

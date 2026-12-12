package com.savagetomato.ice.data.local

import androidx.room.withTransaction
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.SolvedProblem
import javax.inject.Inject

/** Only local writes belong here. Fetch and prepare the full snapshot before opening a transaction. */
class SyncStore @Inject constructor(private val db: IceDatabase) {
    suspend fun replaceUser(
        profile: PlatformProfile,
        ratings: List<RatingPoint>,
        solved: List<SolvedProblem>,
        attempted: List<AttemptedProblemEntity>
    ) {
        val platform = profile.platform.name
        val ratingRows = ratings.map { RatingPointEntity.fromDomain(it) }
        val solvedRows = solved.map { SolvedProblemEntity.fromDomain(it) }
        db.withTransaction {
            db.ratingPointDao().replaceForPlatform(platform, ratingRows)
            db.solvedProblemDao().replaceForPlatform(platform, solvedRows)
            db.attemptedProblemDao().replaceForPlatform(platform, attempted)
            db.profileDao().upsert(ProfileEntity.fromDomain(profile))
        }
    }

    suspend fun clearUser(platform: Platform) = db.withTransaction {
        db.profileDao().deleteByPlatform(platform.name)
        db.ratingPointDao().deleteByPlatform(platform.name)
        db.solvedProblemDao().deleteByPlatform(platform.name)
        db.attemptedProblemDao().deleteByPlatform(platform.name)
    }

    suspend fun replaceCatalog(
        platform: Platform,
        contests: List<CatalogContestEntity>,
        problems: List<CatalogProblemEntity>
    ) {
        check(contests.isNotEmpty() && problems.isNotEmpty()) { "Incomplete ${platform.name} practice catalog" }
        db.withTransaction {
            db.catalogContestDao().replaceForPlatform(platform.name, contests)
            db.catalogProblemDao().replaceForPlatform(platform.name, problems)
        }
    }

    suspend fun clearCache() = db.withTransaction {
        db.profileDao().deleteAll()
        db.ratingPointDao().deleteAll()
        db.solvedProblemDao().deleteAll()
        db.attemptedProblemDao().deleteAll()
        db.contestDao().deleteAll()
        db.problemDifficultyDao().deleteAll()
        db.catalogContestDao().deleteAll()
        db.catalogProblemDao().deleteAll()
    }
}

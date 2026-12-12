package com.savagetomato.ice.di

import android.util.Log
import com.savagetomato.ice.data.local.CatalogContestDao
import com.savagetomato.ice.data.local.IceDatabase
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.local.SyncStore
import com.savagetomato.ice.data.remote.AtCoderApi
import com.savagetomato.ice.data.remote.AtCoderContestScraper
import com.savagetomato.ice.data.remote.CodeforcesApi
import com.savagetomato.ice.data.remote.KenkooooApi
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.ContestNotificationScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun repository(
        codeforcesApi: CodeforcesApi,
        atCoderApi: AtCoderApi,
        kenkooooApi: KenkooooApi,
        atCoderScraper: AtCoderContestScraper,
        database: IceDatabase,
        catalogContestDao: CatalogContestDao,
        settingsDataStore: SettingsDataStore,
        syncStore: SyncStore,
        notificationScheduler: ContestNotificationScheduler,
        @ApplicationScope appScope: CoroutineScope
    ): IceRepository = IceRepository(
        codeforcesApi = codeforcesApi,
        atCoderApi = atCoderApi,
        kenkooooApi = kenkooooApi,
        atCoderScraper = atCoderScraper,
        profileDao = database.profileDao(),
        ratingPointDao = database.ratingPointDao(),
        solvedProblemDao = database.solvedProblemDao(),
        contestDao = database.contestDao(),
        problemDifficultyDao = database.problemDifficultyDao(),
        catalogContestDao = catalogContestDao,
        catalogProblemDao = database.catalogProblemDao(),
        attemptedProblemDao = database.attemptedProblemDao(),
        settingsDataStore = settingsDataStore,
        syncStore = syncStore,
        onContestsSynced = {
            runSuspendCatching { notificationScheduler.rescheduleAll() }
                .onFailure { Log.w("IceNotifications", "Could not reconcile alerts after sync", it) }
        },
        appScope = appScope
    )
}

package com.savagetomato.ice

import com.savagetomato.ice.data.local.CatalogContestDao
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.ApplicationScope
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.util.runSuspendCatching
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Singleton
class StartupCaches @Inject constructor(
    @ApplicationScope private val appScope: CoroutineScope,
    private val catalogContestDao: CatalogContestDao,
    settingsDataStore: SettingsDataStore,
    private val repository: IceRepository
) {
    val settingsSnapshotFlow: StateFlow<UserSettings?> = settingsDataStore.settingsFlow.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    fun warmUpCaches() {
        appScope.launch {
            runSuspendCatching { repository.dashboardDataFlow.first() }
            runSuspendCatching { repository.upcomingContestsFlow.first() }
            for (platform in Platform.entries) {
                runSuspendCatching {
                    if (catalogContestDao.countByPlatform(platform.name) > 0) {
                        repository.observePracticeContests(platform).first()
                    }
                }
            }
        }
    }
}

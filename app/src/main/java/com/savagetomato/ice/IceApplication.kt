package com.savagetomato.ice

import android.app.Application
import android.content.res.Configuration
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration as WorkConfiguration
import android.util.Log
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.ApplicationScope
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.AutoSyncScheduler
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.widget.WidgetUpdates
import com.savagetomato.ice.diagnostics.CrashReports
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class IceApplication : Application(), WorkConfiguration.Provider {
    @Inject lateinit var startupCaches: StartupCaches
    @Inject lateinit var repository: IceRepository
    @Inject lateinit var notificationScheduler: ContestNotificationScheduler
    @Inject lateinit var autoSyncScheduler: AutoSyncScheduler
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: WorkConfiguration
        get() = WorkConfiguration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        CrashReports.install(this) { startupCaches.settingsSnapshotFlow.value?.updates?.saveCrashes == true }
        startupCaches.warmUpCaches()
        appScope.launch {
            runSuspendCatching {
                val settings = startupCaches.settingsSnapshotFlow.filterNotNull().first()
                autoSyncScheduler.updateSchedule(settings.syncMode, settings.autoSyncFrequency, settings.syncWifiOnly)
            }.onFailure { Log.w("IceBackground", "Could not restore auto-sync schedule", it) }
        }
        appScope.launch {
            runSuspendCatching { notificationScheduler.rescheduleAll() }
                .onFailure { Log.w("IceNotifications", "Could not restore notification schedules", it) }
        }
        WidgetUpdates.onConfigurationChanged(resources.configuration)
        WidgetUpdates.observe(this, repository, appScope)
    }
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        WidgetUpdates.onConfigurationChanged(newConfig)
    }
}

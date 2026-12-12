package com.savagetomato.ice.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.hilt.work.HiltWorker
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.SyncMode
import java.util.concurrent.TimeUnit
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@HiltWorker
class AutoSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: IceRepository,
    private val settings: SettingsDataStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        if (settings.getSettings().syncMode == SyncMode.AUTO) {
            repository.syncAll(force = true).getOrThrow()
        }
        Result.success()
    }
}

class AutoSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun updateSchedule(
        syncMode: SyncMode,
        frequency: AutoSyncFrequency,
        wifiOnly: Boolean = false
    ) {
        val workManager = WorkManager.getInstance(context)
        if (syncMode != SyncMode.AUTO) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoSyncWorker>(
            frequency.hours,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "ice_auto_sync"
    }
}

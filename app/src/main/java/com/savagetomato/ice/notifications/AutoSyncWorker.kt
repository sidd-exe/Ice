package com.savagetomato.ice.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.SyncMode
import java.util.concurrent.TimeUnit

class AutoSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as? IceApplication)?.container?.repository
            ?: return Result.failure()
        val result = repo.syncAll(force = true)
        return if (result.isSuccess) Result.success() else Result.retry()
    }
}

class AutoSyncScheduler(
    private val context: Context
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

package com.savagetomato.ice.notification

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.isEligibleForUser
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Instant
import java.time.ZonedDateTime

// Type 1 (24h) & Type 3 (30m) Eligible Contest Reminder Worker
@HiltWorker
class EligibleContestReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val delivery: ContestAlertDelivery
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        val alert = when (inputData.getString(KEY_REMINDER_TYPE)) {
            TYPE_24H -> ContestAlert.ELIGIBLE_24H
            TYPE_30M -> ContestAlert.ELIGIBLE_30M
            else -> return@runBackgroundWork Result.failure()
        }
        delivery.deliver(alert, inputData.getString(KEY_CONTEST_ID).orEmpty(), inputData.scheduledStart())
        Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_24H = "24h"
        const val TYPE_30M = "30m"
    }
}

// Type 2: Daily Digest Worker (fires once daily at user-configured time)
@HiltWorker
class DailyDigestWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: IceRepository,
    private val settingsDataStore: SettingsDataStore,
    private val scheduler: ContestNotificationScheduler,
    private val notifications: IceNotificationManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        val settings = settingsDataStore.getSettings()
        if (!settings.dailyDigestEnabled) return@runBackgroundWork Result.success()

        val now = ZonedDateTime.now()
        scheduler.scheduleDailyDigest(settings, now)
        if (!inputData.matchesReminderOccurrence(now, settings.dailyDigestHour, settings.dailyDigestMinute)) {
            return@runBackgroundWork skipped("digest occurrence changed or expired")
        }
        val (cfRating, acRating) = repository.notificationRatings(settings)
        val contests = repository.getCachedContests()
        val today = now.toLocalDate()
        val nowSec = now.toEpochSecond()

        val eligibleToday = contests
            .filter { contest ->
                if (contest.startTimeSeconds <= nowSec) return@filter false
                val contestDate = Instant.ofEpochSecond(contest.startTimeSeconds)
                    .atZone(now.zone)
                    .toLocalDate()
                if (contestDate != today) return@filter false
                contest.isEligibleForUser(
                    cfHandle = settings.cfHandle,
                    acHandle = settings.acHandle,
                    cfRating = cfRating,
                    acRating = acRating
                )
            }
            .sortedBy { it.startTimeSeconds }

        if (eligibleToday.isNotEmpty()) {
            notifications.postDailyDigest(eligibleToday, today.toEpochDay())
        }
        Result.success()
    }
}

// Type 4: Post the system-managed countdown or a plain reminder.
@HiltWorker
class LiveCountdownStartWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val delivery: ContestAlertDelivery
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        val id = inputData.getString(KEY_CONTEST_ID).orEmpty()
        val start = inputData.scheduledStart()
        delivery.deliver(
            ContestAlert.BELLED,
            id,
            start,
            inputData.getLong(ContestNotificationScheduler.KEY_LEAD_MINUTES, 0L)
        )
        if (id == TEST_ID) delivery.trackTestCountdown(start)
        Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
    }
}

// Type 5: Posts at or shortly after the scheduled start.
@HiltWorker
class ContestStartedWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val delivery: ContestAlertDelivery
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        delivery.deliver(ContestAlert.STARTED, inputData.getString(KEY_CONTEST_ID).orEmpty(), inputData.scheduledStart())
        Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
    }
}

private fun androidx.work.Data.scheduledStart(): Long =
    getLong(ContestNotificationScheduler.KEY_START_SECONDS, 0L)

private fun skipped(reason: String): androidx.work.ListenableWorker.Result {
    Log.d("IceNotifications", "Skipping contest or digest alert: $reason")
    return androidx.work.ListenableWorker.Result.success()
}

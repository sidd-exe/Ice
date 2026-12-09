package com.savagetomato.ice.notification

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.domain.model.contestPageUrl
import com.savagetomato.ice.domain.model.isEligibleForUser
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Type 1 (24h) & Type 3 (30m) Eligible Contest Reminder Worker
class EligibleContestReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contestId = inputData.getString(KEY_CONTEST_ID).orEmpty()
        val reminderType = inputData.getString(KEY_REMINDER_TYPE).orEmpty()
        if (contestId.isBlank()) return Result.success()

        val app = applicationContext as? IceApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsDataStore.getSettings()
        val contest = container.repository.getCachedContestById(contestId) ?: return Result.success()

        // Skip if already belled (Type 4 handles belled contests)
        if (contest.isReminderScheduled) return Result.success()

        val nowSec = System.currentTimeMillis() / 1000L
        if (contest.startTimeSeconds <= nowSec) return Result.success()

        val dashboard = container.repository.dashboardDataFlow.first()
        val eligible = contest.isEligibleForUser(
            cfHandle = settings.cfHandle,
            acHandle = settings.acHandle,
            cfRating = dashboard.cfProfile?.rating,
            acRating = dashboard.acProfile?.rating
        )
        if (!eligible) return Result.success()

        val notifManager = IceNotificationManager(applicationContext)
        when (reminderType) {
            TYPE_24H -> if (settings.eligible24hReminderEnabled) {
                notifManager.postEligible24hReminder(contest)
            }
            TYPE_30M -> if (settings.eligible30mReminderEnabled) {
                notifManager.postEligible30mReminder(contest)
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_24H = "24h"
        const val TYPE_30M = "30m"
    }
}

// Type 2: Daily Digest Worker (fires once daily at user-configured time)
class DailyDigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? IceApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsDataStore.getSettings()
        if (!settings.dailyDigestEnabled) return Result.success()

        val dashboard = container.repository.dashboardDataFlow.first()
        val contests = container.repository.getCachedContests()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nowSec = System.currentTimeMillis() / 1000L

        val eligibleToday = contests
            .filter { contest ->
                if (contest.startTimeSeconds <= nowSec) return@filter false
                val contestDate = Instant.ofEpochSecond(contest.startTimeSeconds)
                    .atZone(zone)
                    .toLocalDate()
                if (contestDate != today) return@filter false
                contest.isEligibleForUser(
                    cfHandle = settings.cfHandle,
                    acHandle = settings.acHandle,
                    cfRating = dashboard.cfProfile?.rating,
                    acRating = dashboard.acProfile?.rating
                )
            }
            .sortedBy { it.startTimeSeconds }

        if (eligibleToday.isNotEmpty()) {
            IceNotificationManager(applicationContext).postDailyDigest(eligibleToday)
        }
        return Result.success()
    }
}

// Type 4 Scheduled Trigger: Launches LiveContestService at T - leadTime
class LiveCountdownStartWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contestId = inputData.getString(KEY_CONTEST_ID).orEmpty()
        if (contestId.isBlank()) return Result.success()

        val app = applicationContext as? IceApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsDataStore.getSettings()
        if (!settings.liveNotificationsEnabled) return Result.success()

        val contest = container.repository.getCachedContestById(contestId) ?: return Result.success()
        if (!contest.isReminderScheduled) return Result.success()

        val nowMillis = System.currentTimeMillis()
        if (contest.startTimeSeconds * 1000L <= nowMillis) return Result.success()

        val serviceIntent = Intent(applicationContext, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_START
            putExtra(LiveContestService.EXTRA_CONTEST_ID, contest.id)
            putExtra(LiveContestService.EXTRA_CONTEST_NAME, contest.name)
            putExtra(LiveContestService.EXTRA_PLATFORM_NAME, IceNotificationManager.platformLabel(contest.platform))
            putExtra(LiveContestService.EXTRA_START_TIME_SECONDS, contest.startTimeSeconds)
            putExtra(LiveContestService.EXTRA_ALERT_START_MILLIS, nowMillis)
            putExtra(LiveContestService.EXTRA_REGISTER_URL, contest.registerUrl)
            putExtra(LiveContestService.EXTRA_CONTEST_PAGE_URL, contest.contestPageUrl())
            putExtra(LiveContestService.EXTRA_IS_DEBUG_TEST, false)
            putExtra(LiveContestService.EXTRA_LIVE_UPDATES_ENABLED, settings.liveUpdatesEnabled)
        }
        runCatching {
            ContextCompat.startForegroundService(applicationContext, serviceIntent)
        }
        return Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
    }
}

// Type 5 Backup Trigger: Fires at exact T = 0 if LiveContestService was killed
class ContestStartedWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contestId = inputData.getString(KEY_CONTEST_ID).orEmpty()
        if (contestId.isBlank()) return Result.success()

        val app = applicationContext as? IceApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsDataStore.getSettings()
        if (!settings.contestStartedAlertEnabled) return Result.success()

        val contest = container.repository.getCachedContestById(contestId) ?: return Result.success()
        if (!contest.isReminderScheduled) return Result.success()

        // Ensure LiveContestService is stopped
        val cancelIntent = Intent(applicationContext, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_CANCEL
            putExtra(LiveContestService.EXTRA_CONTEST_ID, contest.id)
        }
        runCatching { applicationContext.startService(cancelIntent) }

        IceNotificationManager(applicationContext).postContestStartedAlert(
            contestId = contest.id,
            platformName = IceNotificationManager.platformLabel(contest.platform),
            contestName = contest.name,
            contestPageUrl = contest.contestPageUrl()
        )
        return Result.success()
    }

    companion object {
        const val KEY_CONTEST_ID = "contest_id"
    }
}

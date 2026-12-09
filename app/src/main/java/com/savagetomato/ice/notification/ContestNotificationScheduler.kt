package com.savagetomato.ice.notification

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.contestPageUrl
import com.savagetomato.ice.domain.model.isEligibleForUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ContestNotificationScheduler(
    private val context: Context
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    private val notifManager = IceNotificationManager(context)

    fun scheduleBelledContest(
        contest: Contest,
        settings: UserSettings,
        postConfirmation: Boolean = true
    ) {
        val nowMillis = System.currentTimeMillis()
        val contestStartMillis = contest.startTimeSeconds * 1000L
        val timeLeftMillis = contestStartMillis - nowMillis
        if (timeLeftMillis <= 0L) return

        // Cancel redundant eligible alerts for this contest since it's now belled
        cancelEligibleAlertsForContest(contest.id)

        val leadTimeMinutes = settings.reminderLeadTime.minutes
        val leadTimeMillis = leadTimeMinutes * 60_000L

        if (settings.liveNotificationsEnabled) {
            if (timeLeftMillis <= leadTimeMillis) {
                workManager.cancelUniqueWork(liveStartWorkName(contest.id))
                val serviceIntent = Intent(context, LiveContestService::class.java).apply {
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
                runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
            } else {
                val delayMillis = (timeLeftMillis - leadTimeMillis).coerceAtLeast(0L)
                val request = OneTimeWorkRequestBuilder<LiveCountdownStartWorker>()
                    .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf(LiveCountdownStartWorker.KEY_CONTEST_ID to contest.id))
                    .addTag(TAG_BELLED_LIVE)
                    .build()
                workManager.enqueueUniqueWork(
                    liveStartWorkName(contest.id),
                    ExistingWorkPolicy.REPLACE,
                    request
                )
                if (postConfirmation) {
                    notifManager.postReminderConfirmation(contest, leadTimeMinutes)
                }
            }
        } else {
            workManager.cancelUniqueWork(liveStartWorkName(contest.id))
            if (postConfirmation) {
                notifManager.postReminderConfirmation(contest, leadTimeMinutes)
            }
        }

        if (settings.contestStartedAlertEnabled) {
            val startedRequest = OneTimeWorkRequestBuilder<ContestStartedWorker>()
                .setInitialDelay(timeLeftMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(ContestStartedWorker.KEY_CONTEST_ID to contest.id))
                .addTag(TAG_BELLED_STARTED)
                .build()
            workManager.enqueueUniqueWork(
                contestStartedWorkName(contest.id),
                ExistingWorkPolicy.REPLACE,
                startedRequest
            )
        } else {
            workManager.cancelUniqueWork(contestStartedWorkName(contest.id))
        }
    }

    fun cancelBelledContest(contestId: String) {
        workManager.cancelUniqueWork(liveStartWorkName(contestId))
        workManager.cancelUniqueWork(contestStartedWorkName(contestId))
        val cancelIntent = Intent(context, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_CANCEL
            putExtra(LiveContestService.EXTRA_CONTEST_ID, contestId)
        }
        runCatching { context.startService(cancelIntent) }
        notifManager.cancelAllForContest(contestId)
    }

    fun scheduleDailyDigest(settings: UserSettings) {
        if (!settings.dailyDigestEnabled) {
            workManager.cancelUniqueWork(DAILY_DIGEST_WORK_NAME)
            return
        }

        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var target = now
            .withHour(settings.dailyDigestHour.coerceIn(0, 23))
            .withMinute(settings.dailyDigestMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val initialDelayMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L)

        val request = PeriodicWorkRequestBuilder<DailyDigestWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .addTag(TAG_DAILY_DIGEST)
            .build()

        workManager.enqueueUniquePeriodicWork(
            DAILY_DIGEST_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun reschedulePracticeReminder() {
        val app = context.applicationContext as? IceApplication ?: return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val settings = app.container.settingsDataStore.getSettings()
            reschedulePracticeReminder(settings)
        }
    }

    fun reschedulePracticeReminder(
        settings: UserSettings,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ) {
        if (!settings.practiceReminderEnabled) {
            cancelPracticeReminder()
            return
        }

        val delayMillis = computeNextPracticeReminderDelayMillis(
            now = now,
            hour = settings.practiceReminderHour,
            minute = settings.practiceReminderMinute,
            days = settings.practiceReminderDays
        )
        if (delayMillis == null) {
            cancelPracticeReminder()
            return
        }

        val request = OneTimeWorkRequestBuilder<PracticeReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(TAG_PRACTICE_REMINDER)
            .build()

        workManager.enqueueUniqueWork(
            PRACTICE_REMINDER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelPracticeReminder() {
        workManager.cancelUniqueWork(PRACTICE_REMINDER_WORK_NAME)
    }

    fun rescheduleEligibleAlerts(
        contests: List<Contest>,
        dashboardData: DashboardData,
        settings: UserSettings
    ) {
        workManager.cancelAllWorkByTag(TAG_ELIGIBLE_24H)
        workManager.cancelAllWorkByTag(TAG_ELIGIBLE_30M)

        if (!settings.eligible24hReminderEnabled && !settings.eligible30mReminderEnabled) {
            return
        }

        val nowMillis = System.currentTimeMillis()
        val cfRating = dashboardData.cfProfile?.rating
        val acRating = dashboardData.acProfile?.rating

        contests
            .asSequence()
            .filter { !it.isReminderScheduled }
            .filter {
                it.isEligibleForUser(
                    cfHandle = settings.cfHandle,
                    acHandle = settings.acHandle,
                    cfRating = cfRating,
                    acRating = acRating
                )
            }
            .forEach { contest ->
                val startMillis = contest.startTimeSeconds * 1000L
                val timeLeftMillis = startMillis - nowMillis
                if (timeLeftMillis <= 0L) return@forEach

                if (settings.eligible24hReminderEnabled) {
                    val triggerDelay24h = timeLeftMillis - TWENTY_FOUR_HOURS_MILLIS
                    if (triggerDelay24h > 0L) {
                        val req24 = OneTimeWorkRequestBuilder<EligibleContestReminderWorker>()
                            .setInitialDelay(triggerDelay24h, TimeUnit.MILLISECONDS)
                            .setInputData(
                                workDataOf(
                                    EligibleContestReminderWorker.KEY_CONTEST_ID to contest.id,
                                    EligibleContestReminderWorker.KEY_REMINDER_TYPE to EligibleContestReminderWorker.TYPE_24H
                                )
                            )
                            .addTag(TAG_ELIGIBLE_24H)
                            .build()
                        workManager.enqueueUniqueWork(
                            eligible24hWorkName(contest.id),
                            ExistingWorkPolicy.REPLACE,
                            req24
                        )
                    }
                }

                if (settings.eligible30mReminderEnabled) {
                    val triggerDelay30m = timeLeftMillis - THIRTY_MINUTES_MILLIS
                    if (triggerDelay30m > 0L) {
                        val req30 = OneTimeWorkRequestBuilder<EligibleContestReminderWorker>()
                            .setInitialDelay(triggerDelay30m, TimeUnit.MILLISECONDS)
                            .setInputData(
                                workDataOf(
                                    EligibleContestReminderWorker.KEY_CONTEST_ID to contest.id,
                                    EligibleContestReminderWorker.KEY_REMINDER_TYPE to EligibleContestReminderWorker.TYPE_30M
                                )
                            )
                            .addTag(TAG_ELIGIBLE_30M)
                            .build()
                        workManager.enqueueUniqueWork(
                            eligible30mWorkName(contest.id),
                            ExistingWorkPolicy.REPLACE,
                            req30
                        )
                    }
                }
            }
    }

    suspend fun rescheduleAll() {
        val app = context.applicationContext as? IceApplication ?: return
        val repository = app.container.repository
        val settings = app.container.settingsDataStore.getSettings()
        val contests = repository.upcomingContestsFlow.first()
        val dashboardData = repository.dashboardDataFlow.first()

        scheduleDailyDigest(settings)
        reschedulePracticeReminder(settings)
        rescheduleEligibleAlerts(contests, dashboardData, settings)

        val nowSec = System.currentTimeMillis() / 1000L
        contests
            .filter { it.isReminderScheduled && it.startTimeSeconds > nowSec }
            .forEach { contest ->
                scheduleBelledContest(contest, settings, postConfirmation = false)
            }
    }

    private fun cancelEligibleAlertsForContest(contestId: String) {
        workManager.cancelUniqueWork(eligible24hWorkName(contestId))
        workManager.cancelUniqueWork(eligible30mWorkName(contestId))
    }

    private fun eligible24hWorkName(contestId: String): String = "eligible_24h_$contestId"
    private fun eligible30mWorkName(contestId: String): String = "eligible_30m_$contestId"
    private fun liveStartWorkName(contestId: String): String = "live_start_$contestId"
    private fun contestStartedWorkName(contestId: String): String = "contest_started_$contestId"

    companion object {
        private const val DAILY_DIGEST_WORK_NAME = "ice_daily_digest"
        private const val PRACTICE_REMINDER_WORK_NAME = "ice_practice_reminder"
        private const val TAG_ELIGIBLE_24H = "tag_eligible_24h"
        private const val TAG_ELIGIBLE_30M = "tag_eligible_30m"
        private const val TAG_DAILY_DIGEST = "tag_daily_digest"
        private const val TAG_PRACTICE_REMINDER = "tag_practice_reminder"
        private const val TAG_BELLED_LIVE = "tag_belled_live"
        private const val TAG_BELLED_STARTED = "tag_belled_started"

        private const val TWENTY_FOUR_HOURS_MILLIS = 24L * 60L * 60L * 1000L
        private const val THIRTY_MINUTES_MILLIS = 30L * 60L * 1000L
    }
}

internal fun computeNextPracticeReminderDelayMillis(
    now: ZonedDateTime,
    hour: Int,
    minute: Int,
    days: Set<Int>
): Long? {
    val validDays = days.filter { it in 1..7 }.toSet()
    if (validDays.isEmpty()) return null

    val clampedHour = hour.coerceIn(0, 23)
    val clampedMinute = minute.coerceIn(0, 59)

    for (offsetDays in 0L..7L) {
        val candidate = now.plusDays(offsetDays)
            .withHour(clampedHour)
            .withMinute(clampedMinute)
            .withSecond(0)
            .withNano(0)
        if (candidate.dayOfWeek.value in validDays && candidate.isAfter(now)) {
            return Duration.between(now, candidate).toMillis().coerceAtLeast(1L)
        }
    }
    return null
}

package com.savagetomato.ice.notification

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.savagetomato.ice.data.local.IceDatabase
import com.savagetomato.ice.data.local.ContestEntity
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.di.ApplicationScope
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.isEligibleForUser
import com.savagetomato.ice.domain.util.runSuspendCatching
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContestNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val database: IceDatabase,
    @ApplicationScope private val appScope: CoroutineScope,
    private val notifManager: IceNotificationManager,
    private val alarms: ContestAlarmScheduler
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)
    private val reconciliation = Mutex()

    suspend fun setContestReminder(contest: Contest, scheduled: Boolean) {
        val dao = database.contestDao()
        reconciliation.withLock {
            dao.setReminder(ContestEntity.fromDomain(contest), scheduled)
            if (scheduled) {
                dao.getReminder(contest.id)?.let {
                    scheduleBelledContest(it.toDomain(), settingsDataStore.getSettings())
                }
            } else {
                cancelBelledContest(contest)
            }
        }
        if (!scheduled) rescheduleAll()
    }

    private suspend fun scheduleBelledContest(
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

        val leadTimeMinutes = if (contest.id == TEST_ID) 1L else settings.reminderLeadTime.minutes
        val leadTimeMillis = leadTimeMinutes * 60_000L

        if (!notifManager.wasContestAlertPosted(ContestAlert.BELLED, contest)) {
            val request = OneTimeWorkRequestBuilder<LiveCountdownStartWorker>()
                .setInitialDelay((timeLeftMillis - leadTimeMillis).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(
                    LiveCountdownStartWorker.KEY_CONTEST_ID to contest.id,
                    KEY_START_SECONDS to contest.startTimeSeconds,
                    KEY_LEAD_MINUTES to leadTimeMinutes
                ))
                .addTag(liveStartWorkName(contest.id))
                .build()
            alarms.schedule(ContestAlert.BELLED, contest, contestStartMillis - leadTimeMillis, leadTimeMinutes)
            workManager.enqueueUniqueWork(
                "${liveStartWorkName(contest.id)}_${contest.startTimeSeconds}_$leadTimeMinutes",
                ExistingWorkPolicy.KEEP,
                request
            ).awaitScheduled()
        }
        scheduleStartedAlert(contest, settings, nowMillis)
        if (postConfirmation && timeLeftMillis > leadTimeMillis) {
            notifManager.postReminderConfirmation(contest, leadTimeMinutes, settings.liveNotificationsEnabled)
        }
    }

    private suspend fun scheduleStartedAlert(contest: Contest, settings: UserSettings, nowMillis: Long) {
        val contestStartMillis = contest.startTimeSeconds * 1000L
        if (settings.contestStartedAlertEnabled || contest.id == TEST_ID) {
            if (notifManager.wasContestAlertPosted(ContestAlert.STARTED, contest)) return
            alarms.schedule(ContestAlert.STARTED, contest, contestStartMillis)
            val startedRequest = OneTimeWorkRequestBuilder<ContestStartedWorker>()
                .setInitialDelay((contestStartMillis - nowMillis).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(
                    ContestStartedWorker.KEY_CONTEST_ID to contest.id,
                    KEY_START_SECONDS to contest.startTimeSeconds
                ))
                .addTag(contestStartedWorkName(contest.id))
                .build()
            workManager.enqueueUniqueWork(
                "${contestStartedWorkName(contest.id)}_${contest.startTimeSeconds}",
                ExistingWorkPolicy.KEEP,
                startedRequest
            ).awaitScheduled()
        } else {
            workManager.cancelUniqueWork(contestStartedWorkName(contest.id))
            workManager.cancelAllWorkByTag(contestStartedWorkName(contest.id))
            alarms.cancel(ContestAlert.STARTED, contest.id)
        }
    }

    internal suspend fun testReminder(start: Long?, immediatePromotion: Boolean? = null) = reconciliation.withLock {
        val prefs = context.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE)
        // Invalidate delivery first, retaining the occurrence if cleanup needs a retry.
        val previous = prefs.getLong("start", prefs.getLong("pending_reset", 0L))
        if (previous > 0L) {
            prefs.edit().remove("start").putLong("pending_reset", previous).apply()
            cancelBelledContest(testContest(previous))
            prefs.edit().remove("pending_reset").apply()
        }
        if (start != null) {
            prefs.edit().putLong("start", start).apply()
            val contest = testContest(start)
            val settings = settingsDataStore.getSettings()
            if (immediatePromotion == null) {
                scheduleBelledContest(contest, settings, postConfirmation = false)
            } else {
                // Live previews can start earlier than the scheduled test's one-minute lead.
                scheduleStartedAlert(contest, settings, System.currentTimeMillis())
                notifManager.postBelledReminder(contest, System.currentTimeMillis(), true, immediatePromotion)
            }
        }
    }

    internal suspend fun reminderCount() =
        database.contestDao().getRecentAndUpcomingReminders(System.currentTimeMillis() / 1000 + 1).size

    private fun cancelBelledContest(contest: Contest) {
        val contestId = contest.id
        workManager.cancelUniqueWork(liveStartWorkName(contestId))
        workManager.cancelUniqueWork(contestStartedWorkName(contestId))
        workManager.cancelAllWorkByTag(liveStartWorkName(contestId))
        workManager.cancelAllWorkByTag(contestStartedWorkName(contestId))
        alarms.cancel(ContestAlert.BELLED, contestId)
        alarms.cancel(ContestAlert.STARTED, contestId)
        notifManager.cancelAllForContest(contestId)
        notifManager.clearBellDelivery(contest)
    }

    suspend fun scheduleDailyDigest(
        settings: UserSettings,
        now: ZonedDateTime = ZonedDateTime.now()
    ) {
        workManager.cancelUniqueWork(DAILY_DIGEST_WORK_NAME) // Legacy periodic request.
        if (!settings.dailyDigestEnabled) {
            workManager.cancelAllWorkByTag(TAG_DAILY_DIGEST)
            return
        }
        val target = nextReminderOccurrence(
            now, settings.dailyDigestHour, settings.dailyDigestMinute, ALL_WEEKDAYS
        ) ?: return
        val request = OneTimeWorkRequestBuilder<DailyDigestWorker>()
            .setInitialDelay(Duration.between(now, target).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(calendarInput(target, settings.dailyDigestHour, settings.dailyDigestMinute))
            .addTag(TAG_DAILY_DIGEST)
            .build()

        workManager.enqueueUniqueWork(
            calendarWorkName(DAILY_DIGEST_WORK_NAME, target, settings.dailyDigestHour, settings.dailyDigestMinute),
            ExistingWorkPolicy.KEEP,
            request
        ).awaitScheduled()
    }

    fun reschedulePracticeReminder() {
        appScope.launch {
            runSuspendCatching {
                reconciliation.withLock { reschedulePracticeReminder(settingsDataStore.getSettings()) }
            }.onFailure { Log.w("IceNotifications", "Unable to update practice schedule", it) }
        }
    }

    suspend fun reschedulePracticeReminder(
        settings: UserSettings,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
    ) {
        if (!settings.practiceReminderEnabled) {
            cancelPracticeReminder()
            return
        }

        val target = nextReminderOccurrence(
            now = now,
            hour = settings.practiceReminderHour,
            minute = settings.practiceReminderMinute,
            days = settings.practiceReminderDays
        )
        if (target == null) {
            cancelPracticeReminder()
            return
        }

        val request = OneTimeWorkRequestBuilder<PracticeReminderWorker>()
            .setInitialDelay(Duration.between(now, target).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(calendarInput(target, settings.practiceReminderHour, settings.practiceReminderMinute))
            .addTag(TAG_PRACTICE_REMINDER)
            .build()

        workManager.enqueueUniqueWork(
            calendarWorkName(
                PRACTICE_REMINDER_WORK_NAME, target, settings.practiceReminderHour, settings.practiceReminderMinute
            ),
            ExistingWorkPolicy.KEEP,
            request
        ).awaitScheduled()
    }

    fun cancelPracticeReminder() {
        workManager.cancelAllWorkByTag(TAG_PRACTICE_REMINDER)
    }

    private fun rescheduleEligibleAlerts(
        contests: List<Contest>,
        settings: UserSettings,
        cfRating: Int?,
        acRating: Int?
    ) {
        if (!settings.eligible24hReminderEnabled) workManager.cancelAllWorkByTag(TAG_ELIGIBLE_24H)
        if (!settings.eligible30mReminderEnabled) workManager.cancelAllWorkByTag(TAG_ELIGIBLE_30M)
        if (!settings.eligible30mReminderEnabled) {
            contests.forEach { alarms.cancel(ContestAlert.ELIGIBLE_30M, it.id) }
        }

        if (!settings.eligible24hReminderEnabled && !settings.eligible30mReminderEnabled) {
            return
        }

        val nowMillis = System.currentTimeMillis()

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
                    if ((triggerDelay24h > 0L || ContestAlert.ELIGIBLE_24H.isInWindow(timeLeftMillis / 1000L)) &&
                        !notifManager.wasContestAlertPosted(ContestAlert.ELIGIBLE_24H, contest)
                    ) {
                        val req24 = OneTimeWorkRequestBuilder<EligibleContestReminderWorker>()
                            .setInitialDelay(triggerDelay24h.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                            .setInputData(
                                workDataOf(
                                    EligibleContestReminderWorker.KEY_CONTEST_ID to contest.id,
                                    KEY_START_SECONDS to contest.startTimeSeconds,
                                    EligibleContestReminderWorker.KEY_REMINDER_TYPE to EligibleContestReminderWorker.TYPE_24H
                                )
                            )
                            .addTag(TAG_ELIGIBLE_24H)
                            .addTag(eligible24hWorkName(contest.id))
                            .build()
                        workManager.enqueueUniqueWork(
                            "${eligible24hWorkName(contest.id)}_${contest.startTimeSeconds}",
                            ExistingWorkPolicy.KEEP,
                            req24
                        )
                    }
                }

                if (settings.eligible30mReminderEnabled) {
                    val triggerDelay30m = timeLeftMillis - THIRTY_MINUTES_MILLIS
                    if (!notifManager.wasContestAlertPosted(ContestAlert.ELIGIBLE_30M, contest)) {
                        alarms.schedule(ContestAlert.ELIGIBLE_30M, contest, startMillis - THIRTY_MINUTES_MILLIS)
                        val req30 = OneTimeWorkRequestBuilder<EligibleContestReminderWorker>()
                            .setInitialDelay(triggerDelay30m.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                            .setInputData(
                                workDataOf(
                                    EligibleContestReminderWorker.KEY_CONTEST_ID to contest.id,
                                    KEY_START_SECONDS to contest.startTimeSeconds,
                                    EligibleContestReminderWorker.KEY_REMINDER_TYPE to EligibleContestReminderWorker.TYPE_30M
                                )
                            )
                            .addTag(TAG_ELIGIBLE_30M)
                            .addTag(eligible30mWorkName(contest.id))
                            .build()
                        workManager.enqueueUniqueWork(
                            "${eligible30mWorkName(contest.id)}_${contest.startTimeSeconds}",
                            ExistingWorkPolicy.KEEP,
                            req30
                        )
                    }
                }
            }
    }

    suspend fun rescheduleAll() = reconciliation.withLock {
        val settings = settingsDataStore.getSettings()
        runSuspendCatching { scheduleDailyDigest(settings) }
            .onFailure { Log.w("IceNotifications", "Unable to schedule digest", it) }
        runSuspendCatching { reschedulePracticeReminder(settings) }
            .onFailure { Log.w("IceNotifications", "Unable to schedule practice reminder", it) }

        val nowMillis = System.currentTimeMillis()
        val nowSeconds = nowMillis / 1000L
        database.contestDao().getRecentAndUpcomingReminders(nowSeconds - 30 * 60L)
            .forEach { reminder ->
                val contest = reminder.toDomain()
                runSuspendCatching {
                    if (contest.startTimeSeconds > nowSeconds) {
                        scheduleBelledContest(contest, settings, postConfirmation = false)
                    } else {
                        scheduleStartedAlert(contest, settings, nowMillis)
                    }
                }.onFailure { Log.w("IceNotifications", "Could not restore reminder ${contest.id}", it) }
            }
        val contests = database.contestDao().getAll().map { it.toDomain() }
        val enabled = settings.eligible24hReminderEnabled || settings.eligible30mReminderEnabled
        val profiles = database.profileDao()
        val cfRating = if (enabled) profiles.getRating(Platform.CODEFORCES.name, settings.cfHandle.trim()) else null
        val acRating = if (enabled) profiles.getRating(Platform.ATCODER.name, settings.acHandle.trim()) else null
        rescheduleEligibleAlerts(contests, settings, cfRating, acRating)
    }

    private fun cancelEligibleAlertsForContest(contestId: String) {
        workManager.cancelUniqueWork(eligible24hWorkName(contestId))
        workManager.cancelUniqueWork(eligible30mWorkName(contestId))
        workManager.cancelAllWorkByTag(eligible24hWorkName(contestId))
        workManager.cancelAllWorkByTag(eligible30mWorkName(contestId))
        alarms.cancel(ContestAlert.ELIGIBLE_30M, contestId)
    }

    private fun calendarInput(target: ZonedDateTime, hour: Int, minute: Int) = workDataOf(
        KEY_LOCAL_DATE to target.toLocalDate().toString(),
        KEY_ZONE to target.zone.id,
        KEY_HOUR to hour,
        KEY_MINUTE to minute
    )

    private fun calendarWorkName(name: String, target: ZonedDateTime, hour: Int, minute: Int) =
        "${name}_${target.zone.id}_${target.toEpochSecond()}_${hour}_$minute"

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
        internal const val KEY_START_SECONDS = "start_seconds"
        internal const val KEY_LEAD_MINUTES = "lead_minutes"
        internal const val KEY_LOCAL_DATE = "local_date"
        internal const val KEY_ZONE = "zone"
        internal const val KEY_HOUR = "hour"
        internal const val KEY_MINUTE = "minute"
        private val ALL_WEEKDAYS = (1..7).toSet()

        private const val TWENTY_FOUR_HOURS_MILLIS = 24L * 60L * 60L * 1000L
        private const val THIRTY_MINUTES_MILLIS = 30L * 60L * 1000L
    }
}

internal const val TEST_ID = "ice_scheduled_test"

internal fun testContest(start: Long) = Contest(
    TEST_ID, Platform.ATCODER, "Ice test round (simulated)", start, 3600,
    "https://atcoder.jp/contests/", isReminderScheduled = true
)

// A recurring worker must not finish until WorkManager has persisted its successor.
private suspend fun Operation.awaitScheduled() {
    runSuspendCatching { await() }.exceptionOrNull()?.let { throw IOException("Could not persist reminder", it) }
}

internal fun computeNextPracticeReminderDelayMillis(
    now: ZonedDateTime,
    hour: Int,
    minute: Int,
    days: Set<Int>
): Long? = nextReminderOccurrence(now, hour, minute, days)
    ?.let { Duration.between(now, it).toMillis().coerceAtLeast(1L) }

internal fun nextReminderOccurrence(
    now: ZonedDateTime,
    hour: Int,
    minute: Int,
    days: Set<Int>
): ZonedDateTime? {
    val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    for (offsetDays in 0L..7L) {
        val candidate = now.toLocalDate().plusDays(offsetDays).atTime(time).atZone(now.zone)
        if (candidate.dayOfWeek.value in days && candidate.isAfter(now)) {
            return candidate
        }
    }
    return null
}

internal fun androidx.work.Data.matchesReminderOccurrence(
    now: ZonedDateTime,
    hour: Int,
    minute: Int
): Boolean {
    val scheduledDate = getString(ContestNotificationScheduler.KEY_LOCAL_DATE) ?: return true
    return scheduledDate == now.toLocalDate().toString() &&
        getString(ContestNotificationScheduler.KEY_ZONE) == now.zone.id &&
        getInt(ContestNotificationScheduler.KEY_HOUR, -1) == hour &&
        getInt(ContestNotificationScheduler.KEY_MINUTE, -1) == minute &&
        !now.isBefore(
            now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).atZone(now.zone)
        )
}

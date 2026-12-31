package com.savagetomato.ice.notification

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.contestPageUrl
import com.savagetomato.ice.domain.model.isEligibleForUser
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.widget.WidgetUpdates
import javax.inject.Inject

internal enum class ContestAlert {
    ELIGIBLE_24H, ELIGIBLE_30M, BELLED, STARTED;

    fun isInWindow(secondsToStart: Long, leadMinutes: Long = 0L): Boolean = when (this) {
        ELIGIBLE_24H -> secondsToStart in (22 * 60 * 60L)..(24 * 60 * 60L)
        ELIGIBLE_30M -> secondsToStart in 1L..(30 * 60L)
        BELLED -> secondsToStart in 1L..(leadMinutes * 60L)
        STARTED -> secondsToStart in -30 * 60L..0L
    }
}

class ContestAlertDelivery @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: IceRepository,
    private val settingsDataStore: SettingsDataStore,
    private val notifications: IceNotificationManager
) {
    internal suspend fun deliver(
        alert: ContestAlert,
        id: String,
        scheduledStart: Long,
        scheduledLead: Long = 0L
    ) {
        if (id.isBlank()) return
        val settings = settingsDataStore.getSettings()
        val test = id == TEST_ID
        val contest = if (test) {
            val start = context.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE).getLong("start", 0L)
            if (start <= 0 || start != scheduledStart) return
            testContest(start)
        } else when (alert) {
            ContestAlert.BELLED, ContestAlert.STARTED -> repository.getContestReminder(id)
            ContestAlert.ELIGIBLE_24H, ContestAlert.ELIGIBLE_30M -> repository.getCachedContestById(id)
        } ?: return skip(alert, "contest unavailable or reminder removed")
        val start = contest.startTimeSeconds
        if (scheduledStart > 0 && scheduledStart != start) return skip(alert, "contest time changed")
        val nowMillis = System.currentTimeMillis()
        val secondsToStart = start - nowMillis / 1000L

        when (alert) {
            ContestAlert.STARTED -> {
                if (!contest.isReminderScheduled || (!test && !settings.contestStartedAlertEnabled)) return
                if (!alert.isInWindow(secondsToStart)) return skip(alert, "outside start alert window")
                notifications.postContestStartedAlert(
                    contestId = id,
                    platformName = IceNotificationManager.platformLabel(contest.platform),
                    contestName = contest.name,
                    contestPageUrl = if (test) "" else contest.contestPageUrl(),
                    occurrence = start
                )
                // A reminder may wake the device before the non-waking widget alarm runs.
                runSuspendCatching {
                    if (WidgetUpdates.hasContestWidget(context)) WidgetUpdates.refreshNextContest(context)
                }.onFailure { Log.w("IceNotifications", "Widget refresh failed", it) }
            }
            ContestAlert.BELLED -> {
                if (!contest.isReminderScheduled) return
                val lead = if (test) 1L else settings.reminderLeadTime.minutes
                if (scheduledLead > 0L && scheduledLead != lead) return skip(alert, "lead time changed")
                if (!alert.isInWindow(secondsToStart, lead)) return skip(alert, "outside reminder window")
                val countdown = test || settings.liveNotificationsEnabled
                notifications.postBelledReminder(contest, nowMillis, countdown, settings.liveUpdatesEnabled)
            }
            ContestAlert.ELIGIBLE_24H, ContestAlert.ELIGIBLE_30M -> {
                if (contest.isReminderScheduled) return
                val isDayAhead = alert == ContestAlert.ELIGIBLE_24H
                val enabled = if (isDayAhead) settings.eligible24hReminderEnabled else settings.eligible30mReminderEnabled
                if (!enabled || !alert.isInWindow(secondsToStart)) return skip(alert, "disabled or outside reminder window")
                val (cfRating, acRating) = repository.notificationRatings(settings)
                if (!contest.isEligibleForUser(settings.cfHandle, settings.acHandle, cfRating, acRating)) {
                    return skip(alert, "contest ineligible")
                }
                if (isDayAhead) notifications.postEligible24hReminder(contest)
                else notifications.postEligible30mReminder(contest)
            }
        }
    }

    private fun skip(alert: ContestAlert, reason: String) {
        Log.d("IceNotifications", "Skipping $alert: $reason")
    }
}

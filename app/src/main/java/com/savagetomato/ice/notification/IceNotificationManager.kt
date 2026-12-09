package com.savagetomato.ice.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.savagetomato.ice.MainActivity
import com.savagetomato.ice.R
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.navigation.IceRoutes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class IceNotificationManager(private val context: Context) {

    private val systemManager: NotificationManager?
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED

    fun canPostPromotedNotifications(): Boolean =
        if (Build.VERSION.SDK_INT >= 36) {
            runCatching { systemManager?.canPostPromotedNotifications() ?: false }.getOrDefault(false)
        } else {
            false
        }

    fun ensureChannels() {
        val manager = systemManager ?: return
        OBSOLETE_CHANNEL_IDS.forEach { oldId ->
            runCatching { manager.deleteNotificationChannel(oldId) }
        }

        if (manager.getNotificationChannel(CHANNEL_ELIGIBLE) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ELIGIBLE,
                    "Eligible Contest Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "24-hour and 30-minute alerts for eligible upcoming contests"
                }
            )
        }

        if (manager.getNotificationChannel(CHANNEL_DAILY_DIGEST) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_DAILY_DIGEST,
                    "Daily Contest Digest",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Morning summary of eligible contests happening today"
                }
            )
        }

        if (manager.getNotificationChannel(CHANNEL_LIVE_COUNTDOWN) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_LIVE_COUNTDOWN,
                    "Live Contest Countdown",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Ongoing progress bar countdown before belled contests start"
                    enableVibration(true)
                }
            )
        }

        if (manager.getNotificationChannel(CHANNEL_CONTEST_STARTED) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_CONTEST_STARTED,
                    "Contest Started Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority alerts when a belled contest begins"
                    enableVibration(true)
                }
            )
        }

        if (manager.getNotificationChannel(CHANNEL_PRACTICE_REMINDERS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PRACTICE_REMINDERS,
                    "Daily Practice Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily reminders to complete your practice queue"
                }
            )
        }
    }

    // Type 1: Eligible Contest in 24 Hours
    fun postEligible24hReminder(contest: Contest) {
        if (!hasPermission()) return
        ensureChannels()
        val manager = systemManager ?: return

        val notifId = eligible24hNotificationId(contest.id)
        val localTime = formatLocalTime(contest.startTimeSeconds)
        val platformName = platformLabel(contest.platform)

        val builder = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Starts tomorrow at $localTime")
            .setContentText("${contest.name} starts tomorrow at $localTime")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${contest.name} starts tomorrow at $localTime")
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        addRegisterAction(builder, contest.registerUrl, notifId + 1)
        addRemindMeAction(builder, contest.id, notifId, notifId + 2)

        runCatching { manager.notify(notifId, builder.build()) }
    }

    // Type 2: Daily Digest (InboxStyle)
    fun postDailyDigest(contestsToday: List<Contest>) {
        if (contestsToday.isEmpty() || !hasPermission()) return
        ensureChannels()
        val manager = systemManager ?: return

        val count = contestsToday.size
        val title = if (count == 1) {
            "1 eligible contest today"
        } else {
            "$count eligible contests today"
        }

        val inboxStyle = NotificationCompat.InboxStyle().setBigContentTitle(title)
        contestsToday.forEach { contest ->
            val timeStr = formatLocalTime(contest.startTimeSeconds)
            inboxStyle.addLine("• ${contest.name} — $timeStr")
        }

        val summaryText = contestsToday.first().let {
            "${it.name} at ${formatLocalTime(it.startTimeSeconds)}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_DIGEST)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle(title)
            .setContentText(if (count == 1) summaryText else "Tap to view today's schedule")
            .setStyle(inboxStyle)
            .setContentIntent(contestsTabPendingIntent(DAILY_DIGEST_NOTIFICATION_ID))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { manager.notify(DAILY_DIGEST_NOTIFICATION_ID, notification) }
    }

    // Type 3: Eligible Contest in 30 Minutes
    fun postEligible30mReminder(contest: Contest) {
        if (!hasPermission()) return
        ensureChannels()
        val manager = systemManager ?: return

        val notifId = eligible30mNotificationId(contest.id)
        val platformName = platformLabel(contest.platform)

        val builder = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Starts in 30 min")
            .setContentText(contest.name)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${contest.name} starts in 30 min")
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        addRegisterAction(builder, contest.registerUrl, notifId + 1)
        addRemindMeAction(builder, contest.id, notifId, notifId + 2)

        runCatching { manager.notify(notifId, builder.build()) }
    }

    // Type 4a: Confirmation when belled and timeLeft > leadTime
    fun postReminderConfirmation(contest: Contest, leadMinutes: Long) {
        if (!hasPermission()) return
        ensureChannels()
        val manager = systemManager ?: return

        val notifId = confirmationNotificationId(contest.id)
        val platformName = platformLabel(contest.platform)
        val leadLabel = formatLeadTime(leadMinutes)

        val notification = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("Reminder set • $platformName")
            .setContentText("Live countdown starts $leadLabel before ${contest.name}")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Live countdown starts $leadLabel before ${contest.name}")
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { manager.notify(notifId, notification) }
    }

    // Type 4b: Live Countdown Progress Bar Notification (with Android 16+ Live Updates / Samsung Now Bar)
    fun buildLiveCountdownNotification(
        contestId: String,
        platformName: String,
        contestName: String,
        registerUrl: String,
        contestPageUrl: String,
        contestStartTimeMillis: Long,
        totalMillis: Long,
        elapsedMillis: Long,
        remainingMillis: Long,
        liveUpdatesEnabled: Boolean
    ): Notification {
        ensureChannels()
        val notifId = liveNotificationId(contestId)
        val safeTotalMillis = totalMillis.coerceAtLeast(1L)
        val safeElapsedMillis = elapsedMillis.coerceIn(0L, safeTotalMillis)
        val safeRemainingMillis = remainingMillis.coerceAtLeast(0L)
        val remainingSeconds = if (safeRemainingMillis <= 0L) {
            0L
        } else {
            ((safeRemainingMillis + 999L) / 1000L).coerceAtLeast(1L)
        }
        val progressValue = ((safeElapsedMillis.toDouble() / safeTotalMillis.toDouble()) * LIVE_PROGRESS_MAX)
            .roundToInt()
            .coerceIn(0, LIVE_PROGRESS_MAX)

        val mins = remainingSeconds / 60L
        val timeLabel = when {
            remainingSeconds <= 0L -> "now"
            mins >= 60L -> "${mins / 60L}h ${mins % 60L}m"
            mins >= 1L -> "$mins min"
            else -> "${remainingSeconds}s"
        }

        val shortCountdown = when {
            remainingSeconds <= 0L -> "LIVE"
            remainingSeconds >= 3600L -> {
                val hrs = remainingSeconds / 3600L
                val remMins = (remainingSeconds % 3600L) / 60L
                if (remMins > 0L) "${hrs}h${remMins}m" else "${hrs}h"
            }
            remainingSeconds >= 60L -> "${remainingSeconds / 60L}m"
            else -> "${remainingSeconds}s"
        }

        if (Build.VERSION.SDK_INT >= 36 && liveUpdatesEnabled) {
            val progressStyle = Notification.ProgressStyle()
                .setProgress(progressValue)
                .setStyledByProgress(true)
                .setProgressSegments(
                    listOf(
                        Notification.ProgressStyle.Segment(LIVE_PROGRESS_MAX)
                            .setColor(0xFF006493.toInt())
                    )
                )

            val builder = Notification.Builder(context, CHANNEL_LIVE_COUNTDOWN)
                .setSmallIcon(R.drawable.ic_stat_ice)
                .setContentTitle("$platformName • Starts in $timeLabel")
                .setContentText(contestName)
                .setContentIntent(contestsTabPendingIntent(notifId))
                .setWhen(contestStartTimeMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setAutoCancel(false)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(shortCountdown)
                .setStyle(progressStyle)

            if (registerUrl.isNotBlank()) {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Register",
                        urlPendingIntent(registerUrl, notifId + 1)
                    ).build()
                )
            }
            if (contestPageUrl.isNotBlank()) {
                builder.addAction(
                    Notification.Action.Builder(
                        null,
                        "Contest Page",
                        urlPendingIntent(contestPageUrl, notifId + 2)
                    ).build()
                )
            }

            return builder.build()
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_LIVE_COUNTDOWN)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Starts in $timeLabel")
            .setContentText(contestName)
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setWhen(contestStartTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setProgress(LIVE_PROGRESS_MAX, progressValue, false)

        if (registerUrl.isNotBlank()) {
            addRegisterAction(builder, registerUrl, notifId + 1)
        }
        if (contestPageUrl.isNotBlank()) {
            val pagePending = urlPendingIntent(contestPageUrl, notifId + 2)
            builder.addAction(0, "Contest Page", pagePending)
        }

        return builder.build()
    }

    // Type 5: Belled Contest Started Alert
    fun postContestStartedAlert(
        contestId: String,
        platformName: String,
        contestName: String,
        contestPageUrl: String
    ) {
        ensureChannels()
        val manager = systemManager ?: return
        manager.cancel(liveNotificationId(contestId))

        if (!hasPermission()) return

        val notifId = startedNotificationId(contestId)
        val bodyIntent = if (contestPageUrl.isNotBlank()) {
            urlPendingIntent(contestPageUrl, notifId)
        } else {
            contestsTabPendingIntent(notifId)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_CONTEST_STARTED)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Contest Started!")
            .setContentText("$contestName has started!")
            .setContentIntent(bodyIntent)
            .setOngoing(false)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (contestPageUrl.isNotBlank()) {
            builder.addAction(0, "Go to Contest", urlPendingIntent(contestPageUrl, notifId + 1))
        }

        runCatching { manager.notify(notifId, builder.build()) }
    }

    // Type 6: Daily Practice Reminder
    fun showPracticeReminderNotification(remainingCount: Int, streakDays: Int) {
        if (!hasPermission()) return
        ensureChannels()
        val manager = systemManager ?: return

        val title = if (remainingCount > 0) {
            "$remainingCount practice ${if (remainingCount == 1) "problem" else "problems"} remaining"
        } else {
            "Time for daily practice"
        }
        val body = if (streakDays > 0) {
            "Keep your $streakDays-day streak going — tap to open Practice."
        } else {
            "Tap to open your daily practice queue."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PRACTICE_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(practiceTabPendingIntent(PRACTICE_REMINDER_NOTIFICATION_ID))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { manager.notify(PRACTICE_REMINDER_NOTIFICATION_ID, notification) }
    }

    fun cancelNotification(notificationId: Int) {
        systemManager?.cancel(notificationId)
    }

    fun cancelAllForContest(contestId: String) {
        val manager = systemManager ?: return
        manager.cancel(eligible24hNotificationId(contestId))
        manager.cancel(eligible30mNotificationId(contestId))
        manager.cancel(confirmationNotificationId(contestId))
        manager.cancel(liveNotificationId(contestId))
        manager.cancel(startedNotificationId(contestId))
    }

    private fun contestsTabPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_NAV_DESTINATION, NAV_CONTESTS)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun practiceTabPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(IceRoutes.EXTRA_NAV_DESTINATION, IceRoutes.DEST_PRACTICE)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun urlPendingIntent(url: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun addRegisterAction(
        builder: NotificationCompat.Builder,
        registerUrl: String,
        requestCode: Int
    ) {
        if (registerUrl.isBlank()) return
        builder.addAction(0, "Register", urlPendingIntent(registerUrl, requestCode))
    }

    private fun addRemindMeAction(
        builder: NotificationCompat.Builder,
        contestId: String,
        notificationId: Int,
        requestCode: Int
    ) {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_REMIND_ME
            putExtra(NotificationActionReceiver.EXTRA_CONTEST_ID, contestId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "Remind Me", pending)
    }

    private fun formatLocalTime(epochSeconds: Long): String =
        Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(TIME_FORMATTER)

    private fun formatLeadTime(minutes: Long): String = when {
        minutes >= 60L && minutes % 60L == 0L -> {
            val hours = minutes / 60L
            if (hours == 1L) "1 hour" else "$hours hours"
        }
        else -> "$minutes min"
    }

    companion object {
        const val EXTRA_NAV_DESTINATION = "extra_nav_destination"
        const val NAV_CONTESTS = "contests"

        const val CHANNEL_ELIGIBLE = "ice_eligible_reminders"
        const val CHANNEL_DAILY_DIGEST = "ice_daily_digest"
        const val CHANNEL_LIVE_COUNTDOWN = "ice_live_countdown_v3"
        const val CHANNEL_CONTEST_STARTED = "ice_contest_started"
        const val CHANNEL_PRACTICE_REMINDERS = "ice_practice_reminders"

        private const val LIVE_PROGRESS_MAX = 1000

        private val OBSOLETE_CHANNEL_IDS = listOf(
            "contest_reminders",
            "contest_live_reminders",
            "live_contest_channel_v2"
        )

        private const val DAILY_DIGEST_NOTIFICATION_ID = 900_001
        private const val PRACTICE_REMINDER_NOTIFICATION_ID = 900_002
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun eligible24hNotificationId(contestId: String): Int = ("24h_$contestId").hashCode()
        fun eligible30mNotificationId(contestId: String): Int = ("30m_$contestId").hashCode()
        fun confirmationNotificationId(contestId: String): Int = ("conf_$contestId").hashCode()
        fun liveNotificationId(contestId: String): Int = ("live_$contestId").hashCode()
        fun startedNotificationId(contestId: String): Int = ("start_$contestId").hashCode()

        fun platformLabel(platform: Platform): String = when (platform) {
            Platform.CODEFORCES -> "Codeforces"
            Platform.ATCODER -> "AtCoder"
        }
    }
}

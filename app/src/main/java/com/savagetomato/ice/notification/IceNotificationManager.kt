package com.savagetomato.ice.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.savagetomato.ice.MainActivity
import com.savagetomato.ice.R
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.contestPageUrl
import com.savagetomato.ice.ui.navigation.IceRoutes
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IceNotificationManager @Inject constructor(@ApplicationContext private val context: Context) {

    private val systemManager: NotificationManager?
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED

    private fun canPost(manager: NotificationManager, channel: String): Boolean {
        ensureChannels()
        val reason = when {
            !hasPermission() -> "permission denied"
            !manager.areNotificationsEnabled() -> "app notifications disabled"
            manager.getNotificationChannel(channel)?.importance == NotificationManager.IMPORTANCE_NONE ->
                "channel disabled"
            else -> return true
        }
        Log.i("IceNotifications", "Skipped $channel: $reason")
        return false
    }

    private val delivered by lazy { context.getSharedPreferences("notification_delivery", Context.MODE_PRIVATE) }

    private fun deliveryKey(id: Int, occurrence: Long) = "delivered:$id:$occurrence"

    internal fun wasContestAlertPosted(alert: ContestAlert, contest: Contest): Boolean {
        val id = when (alert) {
            ContestAlert.ELIGIBLE_24H -> eligible24hNotificationId(contest.id)
            ContestAlert.ELIGIBLE_30M -> eligible30mNotificationId(contest.id)
            ContestAlert.BELLED -> liveNotificationId(contest.id)
            ContestAlert.STARTED -> startedNotificationId(contest.id)
        }
        return delivered.contains(deliveryKey(id, contest.startTimeSeconds))
    }

    @Synchronized
    private fun post(id: Int, notification: Notification, occurrence: Long? = null) {
        // Reset can race a worker that already read the previous simulated round.
        if (occurrence != null && (id == liveNotificationId(TEST_ID) || id == startedNotificationId(TEST_ID)) &&
            context.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE).getLong("start", 0L) != occurrence
        ) return
        val key = occurrence?.let { deliveryKey(id, it) }
        if (key != null && delivered.contains(key)) return
        try {
            val manager = checkNotNull(systemManager) { "Notification service unavailable" }
            if (!canPost(manager, notification.channelId)) return
            manager.notify(id, notification)
        } catch (error: SecurityException) {
            Log.i("IceNotifications", "Android denied delivery to ${notification.channelId}", error)
            return
        } catch (error: RuntimeException) {
            Log.w("IceNotifications", "Could not post to ${notification.channelId}", error)
            // Scheduled work can retry. A failed confirmation must not undo a saved bell.
            if (occurrence != null) throw IOException("Notification service rejected the post", error)
            return
        }
        if (key != null) {
            val now = System.currentTimeMillis()
            val editor = delivered.edit()
            delivered.all.forEach { (entry, timestamp) ->
                if (timestamp is Long && now - timestamp > 7 * 24 * 60 * 60 * 1000L) editor.remove(entry)
            }
            if (!editor.putLong(key, now).commit()) {
                Log.w("IceNotifications", "Could not persist delivery receipt for ${notification.channelId}")
            }
        }
        Log.d("IceNotifications", "Posted to ${notification.channelId}")
    }

    fun canPostPromotedNotifications(): Boolean =
        runCatching { systemManager?.canPostPromotedNotifications() ?: false }.getOrDefault(false)

    fun ensureChannels() {
        val manager = systemManager ?: return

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

        val notifId = eligible24hNotificationId(contest.id)
        val localTime = formatLocalTime(contest.startTimeSeconds)
        val date = Instant.ofEpochSecond(contest.startTimeSeconds).atZone(ZoneId.systemDefault()).toLocalDate()
        val day = if (date == java.time.LocalDate.now()) "today" else "tomorrow"
        val platformName = platformLabel(contest.platform)

        val builder = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Starts $day at $localTime")
            .setContentText("${contest.name} starts $day at $localTime")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${contest.name} starts $day at $localTime")
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        addRegisterAction(builder, contest.registerUrl, notifId + 1)
        addRemindMeAction(builder, contest.id, notifId, notifId + 2)

        post(notifId, builder.build(), contest.startTimeSeconds)
    }

    // Type 2: Daily Digest (InboxStyle)
    fun postDailyDigest(contestsToday: List<Contest>, day: Long) {
        if (contestsToday.isEmpty()) return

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

        post(DAILY_DIGEST_NOTIFICATION_ID, notification, day)
    }

    // Type 3: Eligible Contest in 30 Minutes
    fun postEligible30mReminder(contest: Contest) {

        val notifId = eligible30mNotificationId(contest.id)
        val platformName = platformLabel(contest.platform)
        val startTime = formatLocalTime(contest.startTimeSeconds)

        val builder = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("$platformName • Starts at $startTime")
            .setContentText(contest.name)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${contest.name} starts at $startTime")
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        addRegisterAction(builder, contest.registerUrl, notifId + 1)
        addRemindMeAction(builder, contest.id, notifId, notifId + 2)

        post(notifId, builder.build(), contest.startTimeSeconds)
    }

    // Type 4a: Confirmation when belled and timeLeft > leadTime
    fun postReminderConfirmation(contest: Contest, leadMinutes: Long, showCountdown: Boolean) {

        val notifId = confirmationNotificationId(contest.id)
        val platformName = platformLabel(contest.platform)
        val leadLabel = formatLeadTime(leadMinutes)
        val message = if (showCountdown) {
            "Live countdown starts $leadLabel before ${contest.name}"
        } else {
            "Reminder set for $leadLabel before ${contest.name}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ELIGIBLE)
            .setSmallIcon(R.drawable.ic_stat_ice)
            .setContentTitle("Reminder set • $platformName")
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(message)
            )
            .setContentIntent(contestsTabPendingIntent(notifId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        post(notifId, notification)
    }

    fun postBelledReminder(contest: Contest, nowMillis: Long, leadMinutes: Long, showCountdown: Boolean, promote: Boolean) {
        val startMillis = contest.startTimeSeconds * 1000L
        val remaining = startMillis - nowMillis
        if (remaining <= 0L) return
        val id = liveNotificationId(contest.id)
        val label = platformLabel(contest.platform)
        val window = leadMinutes * 60_000L
        val notification = if (showCountdown) {
            buildLiveCountdownNotification(
                contest.id, label, contest.name, contest.registerUrl, contestPageUrl = contest.contestPageUrl(),
                contestStartTimeMillis = startMillis, totalMillis = window,
                elapsedMillis = (window - remaining).coerceAtLeast(0), remainingMillis = remaining,
                liveUpdatesEnabled = promote, systemManagedCountdown = true
            )
        } else {
            NotificationCompat.Builder(context, CHANNEL_LIVE_COUNTDOWN)
                .setSmallIcon(R.drawable.ic_stat_ice)
                .setContentTitle("$label • Upcoming contest")
                .setContentText(contest.name)
                .setContentIntent(contestsTabPendingIntent(id))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setTimeoutAfter(remaining)
                .setAutoCancel(true)
                .build()
        }
        post(id, notification, contest.startTimeSeconds)
    }

    // Refresh an existing test notification only. Never recreate a dismissed or reset test.
    @Synchronized
    internal fun updateTestProgress(start: Long, promote: Boolean): Boolean {
        val manager = systemManager ?: return false
        val id = liveNotificationId(TEST_ID)
        val remaining = start * 1000L - System.currentTimeMillis()
        if (remaining !in 1L..60_000L || !hasPermission()) return false
        if (context.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE).getLong("start", 0L) != start) return false
        if (manager.activeNotifications.none { it.id == id && it.notification.`when` == start * 1000L }) return false
        val contest = testContest(start)
        val notification = buildLiveCountdownNotification(
            TEST_ID, platformLabel(contest.platform), contest.name, contest.registerUrl, contest.contestPageUrl(),
            start * 1000L, 60_000L, 60_000L - remaining, remaining, promote, systemManagedCountdown = true
        )
        manager.notify(id, notification)
        return true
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
        liveUpdatesEnabled: Boolean,
        systemManagedCountdown: Boolean = false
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
        val title = if (systemManagedCountdown) "$platformName • Starts soon" else "$platformName • Starts in $timeLabel"

        if (liveUpdatesEnabled) {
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
                .setContentTitle(title)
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
                .setProgress(LIVE_PROGRESS_MAX, progressValue, false)
                .setStyle(progressStyle)
            if (systemManagedCountdown) {
                builder.setTimeoutAfter(safeRemainingMillis)
            } else {
                builder.setShortCriticalText(shortCountdown)
            }

            if (Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) {
                try {
                    builder.setRequestPromotedOngoing(true)
                } catch (_: NoSuchMethodError) {
                    // Base Android 16 (API 36.0) does not expose setRequestPromotedOngoing
                }
            }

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
            .setContentTitle(title)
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
        if (systemManagedCountdown) builder.setTimeoutAfter(safeRemainingMillis)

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
        contestPageUrl: String,
        occurrence: Long? = null
    ) {
        cancelNotification(liveNotificationId(contestId))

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

        if (contestId == TEST_ID) builder.setTimeoutAfter(60_000L)
        if (contestPageUrl.isNotBlank()) {
            builder.addAction(0, "Go to Contest", urlPendingIntent(contestPageUrl, notifId + 1))
        }

        post(notifId, builder.build(), occurrence)
    }

    // Type 6: Daily Practice Reminder
    fun showPracticeReminderNotification(remainingCount: Int, streakDays: Int, day: Long) {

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

        post(PRACTICE_REMINDER_NOTIFICATION_ID, notification, day)
    }

    fun cancelNotification(notificationId: Int) {
        systemManager?.cancel(notificationId)
    }

    @Synchronized
    fun cancelAllForContest(contestId: String) {
        val manager = systemManager ?: return
        manager.cancel(eligible24hNotificationId(contestId))
        manager.cancel(eligible30mNotificationId(contestId))
        manager.cancel(confirmationNotificationId(contestId))
        manager.cancel(liveNotificationId(contestId))
        manager.cancel(startedNotificationId(contestId))
    }

    internal fun clearBellDelivery(contest: Contest) {
        delivered.edit()
            .remove(deliveryKey(liveNotificationId(contest.id), contest.startTimeSeconds))
            .apply()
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
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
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

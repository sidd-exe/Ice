package com.savagetomato.ice.notification

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.savagetomato.ice.data.local.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.savagetomato.ice.domain.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

@AndroidEntryPoint
class LiveContestService : Service() {
    @Inject lateinit var settingsDataStore: SettingsDataStore
    @Inject lateinit var notifManager: IceNotificationManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val contestJobs = ConcurrentHashMap<String, Job>()
    private val latestNotifications = ConcurrentHashMap<String, Notification>()
    private val latestSettings = MutableStateFlow(UserSettings())
    @Volatile
    private var activeForegroundContestId: String? = null
    private var settingsCollectorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        settingsCollectorJob = serviceScope.launch {
            settingsDataStore.settingsFlow.collect { latestSettings.value = it }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            if (contestJobs.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        if (intent.action == ACTION_CANCEL) {
            val contestId = intent.getStringExtra(EXTRA_CONTEST_ID).orEmpty()
            if (contestId.isNotBlank()) {
                cancelSingleContest(contestId, notifManager)
            } else {
                contestJobs.keys.toList().forEach { cancelSingleContest(it, notifManager) }
            }
            return START_NOT_STICKY
        }

        val contestId = intent.getStringExtra(EXTRA_CONTEST_ID).orEmpty()
        val contestName = intent.getStringExtra(EXTRA_CONTEST_NAME).orEmpty().ifBlank { "Upcoming Contest" }
        val platformName = intent.getStringExtra(EXTRA_PLATFORM_NAME).orEmpty().ifBlank { "Contest" }
        val startTimeSeconds = intent.getLongExtra(EXTRA_START_TIME_SECONDS, 0L)
        val explicitStartMillis = intent.getLongExtra(EXTRA_START_TIME_MILLIS, -1L)
        val contestStartMillis = if (explicitStartMillis > 0L) explicitStartMillis else startTimeSeconds * 1000L
        val alertStartMillis = intent.getLongExtra(EXTRA_ALERT_START_MILLIS, System.currentTimeMillis())
        val registerUrl = intent.getStringExtra(EXTRA_REGISTER_URL).orEmpty()
        val contestPageUrl = intent.getStringExtra(EXTRA_CONTEST_PAGE_URL).orEmpty()
        val isDebugTest = intent.getBooleanExtra(EXTRA_IS_DEBUG_TEST, false)
        val initialLiveUpdates = intent.getBooleanExtra(EXTRA_LIVE_UPDATES_ENABLED, true)

        if (!notifManager.hasPermission()) {
            if (contestJobs.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }

        val resolvedContestId = contestId.ifBlank { contestName }
        val notifId = IceNotificationManager.liveNotificationId(resolvedContestId)
        val startWindowMillis = alertStartMillis.coerceAtMost(contestStartMillis - 1L)
        val totalMillis = (contestStartMillis - startWindowMillis).coerceAtLeast(1L)

        val nowInitial = System.currentTimeMillis()
        val initialElapsedMillis = (nowInitial - startWindowMillis).coerceIn(0L, totalMillis)
        val initialRemainingMillis = (contestStartMillis - nowInitial).coerceAtLeast(0L)

        val initialNotification = notifManager.buildLiveCountdownNotification(
            contestId = resolvedContestId,
            platformName = platformName,
            contestName = contestName,
            registerUrl = registerUrl,
            contestPageUrl = contestPageUrl,
            contestStartTimeMillis = contestStartMillis,
            totalMillis = totalMillis,
            elapsedMillis = initialElapsedMillis,
            remainingMillis = initialRemainingMillis,
            liveUpdatesEnabled = initialLiveUpdates
        )
        latestNotifications[resolvedContestId] = initialNotification

        val systemManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (activeForegroundContestId == null || activeForegroundContestId == resolvedContestId) {
            activeForegroundContestId = resolvedContestId
            ServiceCompat.startForeground(
                this,
                notifId,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            runCatching { systemManager?.notify(notifId, initialNotification) }
                .onFailure { android.util.Log.w("IceNotifications", "Unable to post countdown", it) }
        }

        contestJobs.remove(resolvedContestId)?.cancel()
        val job = serviceScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            var remainingMillis = initialRemainingMillis
            while (isActive) {
                if (remainingMillis <= 0L) {
                    val shouldPostStarted = isDebugTest || latestSettings.value.contestStartedAlertEnabled
                    finishContestCountdown(
                        contestId = resolvedContestId,
                        notifManager = notifManager,
                        postStarted = shouldPostStarted,
                        platformName = platformName,
                        contestName = contestName,
                        contestPageUrl = contestPageUrl
                    )
                    break
                }

                val nextDelayMillis = if (remainingMillis <= TWO_MINUTES_MILLIS) {
                    remainingMillis.coerceIn(250L, FAST_TICK_INTERVAL_MILLIS)
                } else {
                    (remainingMillis - TWO_MINUTES_MILLIS).coerceAtMost(NORMAL_TICK_INTERVAL_MILLIS)
                }
                delay(nextDelayMillis)

                val nowMillis = System.currentTimeMillis()
                remainingMillis = (contestStartMillis - nowMillis).coerceAtLeast(0L)
                val elapsedMillis = (nowMillis - startWindowMillis).coerceIn(0L, totalMillis)

                if (remainingMillis <= 0L) {
                    continue
                }

                val liveUpdatesEnabled = if (isDebugTest) initialLiveUpdates else latestSettings.value.liveUpdatesEnabled
                val updatedNotification = notifManager.buildLiveCountdownNotification(
                    contestId = resolvedContestId,
                    platformName = platformName,
                    contestName = contestName,
                    registerUrl = registerUrl,
                    contestPageUrl = contestPageUrl,
                    contestStartTimeMillis = contestStartMillis,
                    totalMillis = totalMillis,
                    elapsedMillis = elapsedMillis,
                    remainingMillis = remainingMillis,
                    liveUpdatesEnabled = liveUpdatesEnabled
                )
                latestNotifications[resolvedContestId] = updatedNotification

                try {
                    systemManager?.notify(notifId, updatedNotification)
                } catch (_: SecurityException) {
                    finishContestCountdown(
                        contestId = resolvedContestId,
                        notifManager = notifManager,
                        postStarted = false,
                        platformName = platformName,
                        contestName = contestName,
                        contestPageUrl = contestPageUrl
                    )
                    break
                }
            }
        }
        contestJobs[resolvedContestId] = job
        job.start()

        return START_NOT_STICKY
    }

    private fun cancelSingleContest(contestId: String, notifManager: IceNotificationManager) {
        contestJobs.remove(contestId)?.cancel()
        latestNotifications.remove(contestId)
        notifManager.cancelNotification(IceNotificationManager.liveNotificationId(contestId))
        notifManager.cancelNotification(IceNotificationManager.startedNotificationId(contestId))
        reconcileForegroundOrStop()
    }

    private fun finishContestCountdown(
        contestId: String,
        notifManager: IceNotificationManager,
        postStarted: Boolean,
        platformName: String,
        contestName: String,
        contestPageUrl: String
    ) {
        contestJobs.remove(contestId)
        latestNotifications.remove(contestId)
        notifManager.cancelNotification(IceNotificationManager.liveNotificationId(contestId))
        reconcileForegroundOrStop(contestIdJustEnded = contestId)
        if (postStarted) {
            notifManager.postContestStartedAlert(
                contestId = contestId,
                platformName = platformName,
                contestName = contestName,
                contestPageUrl = contestPageUrl
            )
        }
    }

    @Synchronized
    private fun reconcileForegroundOrStop(contestIdJustEnded: String? = null) {
        val nextId = contestJobs.keys.firstOrNull()
        if (nextId == null) {
            activeForegroundContestId = null
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val currentFg = activeForegroundContestId
        if (currentFg == null || currentFg == contestIdJustEnded || !contestJobs.containsKey(currentFg)) {
            val nextNotification = latestNotifications[nextId]
            if (nextNotification != null) {
                activeForegroundContestId = nextId
                ServiceCompat.startForeground(
                    this,
                    IceNotificationManager.liveNotificationId(nextId),
                    nextNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            }
        }
    }

    override fun onDestroy() {
        settingsCollectorJob?.cancel()
        contestJobs.values.forEach { it.cancel() }
        contestJobs.clear()
        latestNotifications.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.savagetomato.ice.notification.ACTION_START_LIVE"
        const val ACTION_CANCEL = "com.savagetomato.ice.notification.ACTION_CANCEL_LIVE"

        const val EXTRA_CONTEST_ID = "extra_contest_id"
        const val EXTRA_CONTEST_NAME = "extra_contest_name"
        const val EXTRA_PLATFORM_NAME = "extra_platform_name"
        const val EXTRA_START_TIME_SECONDS = "extra_start_time_seconds"
        const val EXTRA_START_TIME_MILLIS = "extra_start_time_millis"
        const val EXTRA_ALERT_START_MILLIS = "extra_alert_start_millis"
        const val EXTRA_REGISTER_URL = "extra_register_url"
        const val EXTRA_CONTEST_PAGE_URL = "extra_contest_page_url"
        const val EXTRA_IS_DEBUG_TEST = "extra_is_debug_test"
        const val EXTRA_LIVE_UPDATES_ENABLED = "extra_live_updates_enabled"

        private const val TWO_MINUTES_MILLIS = 120_000L
        private const val FAST_TICK_INTERVAL_MILLIS = 1_000L
        private const val NORMAL_TICK_INTERVAL_MILLIS = 5_000L
    }
}

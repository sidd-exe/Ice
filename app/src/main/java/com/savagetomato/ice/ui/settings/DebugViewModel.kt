package com.savagetomato.ice.ui.settings

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.domain.model.ContestPreview
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.notification.IceNotificationManager
import com.savagetomato.ice.notification.LiveContestService
import com.savagetomato.ice.widget.ContestWidgetSchedule
import com.savagetomato.ice.widget.WidgetUpdates
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LIVE_ID = "debug_test_contest"

internal enum class Scenario(val title: String, val rounds: Int? = null, val alerts: Boolean = false) {
    FULL("Full simulation", 2, true),
    LIVE("Live countdown", alerts = true),
    BACKGROUND("Background notification", alerts = true),
    START("Contest start", alerts = true),
    SINGLE("Widget countdown", 1),
    ROLLOVER("Widget rollover", 2),
    EMPTY("Empty widget", 0)
}

internal data class DebugRun(val scenario: Scenario, val start: Long, val duration: Int) {
    private val preview = ContestPreview(start, scenario.rounds ?: 0)
    val end get() = preview.end

    fun secondsLeft(now: Long) = (preview.nextBoundary(now) - now).coerceAtLeast(0L).toInt()

    fun progress(now: Long): Float {
        val window = if (now < start) duration else ContestPreview.INTERVAL_SECONDS.toInt()
        return (1f - secondsLeft(now).toFloat() / window).coerceIn(0f, 1f)
    }

    fun phase(now: Long) = when {
        now >= end -> "Test window ended"
        scenario == Scenario.EMPTY -> "Empty widget"
        now >= start && preview.nextBoundary(now) == end -> "No upcoming rounds"
        now >= start -> "Round 2"
        scenario == Scenario.BACKGROUND && now < start - 60 -> "Waiting for reminder"
        else -> "Countdown"
    }
}

internal data class DebugState(
    val run: DebugRun? = null,
    val busy: Boolean = false,
    val status: String = "Ready to test",
    val healthSummary: String = "Checking permissions…",
    val health: String = ""
)

internal suspend fun resetTests(vararg actions: Pair<String, suspend () -> Unit>): List<String> =
    actions.mapNotNull { (name, action) ->
        runSuspendCatching { action() }.exceptionOrNull()?.let { name }
    }

@HiltViewModel
internal class DebugViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scheduler: ContestNotificationScheduler,
    private val manager: IceNotificationManager
) : ViewModel() {
    private val notifications = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val prefs = context.getSharedPreferences("contest_lab", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(DebugState(run = savedRun()))
    val ui = state.asStateFlow()

    private fun savedRun(): DebugRun? {
        val scenario = Scenario.entries.find { it.name == prefs.getString("scenario", null) } ?: return null
        return DebugRun(scenario, prefs.getLong("start", 0), prefs.getInt("duration", 60))
    }

    fun refreshHealth() {
        viewModelScope.launch {
            val (summary, report) = runSuspendCatching { healthReport() }.getOrElse {
                "Health check unavailable" to (it.message ?: "Try again")
            }
            state.update { it.copy(healthSummary = summary, health = report) }
        }
    }

    private suspend fun healthReport(): Pair<String, String> {
        fun channel(id: String) = when (notifications.getNotificationChannel(id)?.importance) {
            null -> "Not created yet"
            NotificationManager.IMPORTANCE_NONE -> "Blocked"
            else -> "Enabled"
        }
        val exact = context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        val restricted = context.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted == true
        val exempt = context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
        val permission = if (notifications.areNotificationsEnabled()) "Notifications allowed" else "Notifications blocked"
        val alarm = if (exact) "Exact alarms on" else "Exact alarms off"
        return "$permission · $alarm" to listOf(
            permission,
            "Countdown: ${channel(IceNotificationManager.CHANNEL_LIVE_COUNTDOWN)}",
            "Contest start: ${channel(IceNotificationManager.CHANNEL_CONTEST_STARTED)}",
            "Exact alarms: ${if (exact) "Allowed" else "Off · delivery may be delayed"}",
            "Background activity: ${if (restricted) "Restricted" else "Allowed"}",
            "Battery optimization: ${if (exempt) "Off" else "On"}",
            "Upcoming saved reminders: ${scheduler.reminderCount()}"
        ).joinToString("\n")
    }

    fun run(scenario: Scenario?, seconds: Int, elapsed: Int, liveUpdatesEnabled: Boolean) {
        if (state.value.busy) return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runSuspendCatching {
                scenario?.let(::validate)
                withContext(NonCancellable) {
                    val failures = cleanUp()
                    check(failures.isEmpty()) { "Retry reset · " + failures.joinToString() }
                    if (scenario != null) start(scenario, seconds, elapsed, liveUpdatesEnabled)
                }
            }
            val status = result.fold(
                onSuccess = { if (scenario == null) "Tests cleared · real schedule restored" else "Scheduled timeline" },
                onFailure = { it.message ?: "Test failed · check system health" }
            )
            state.update { it.copy(busy = false, status = status, run = savedRun()) }
            refreshHealth()
        }
    }

    private fun validate(scenario: Scenario) {
        if (scenario.rounds != null) check(WidgetUpdates.hasContestWidget(context)) {
            "Add the Next Up Contest widget to your home screen first."
        }
        if (scenario.alerts) {
            val channels = listOf(IceNotificationManager.CHANNEL_LIVE_COUNTDOWN, IceNotificationManager.CHANNEL_CONTEST_STARTED)
            check(manager.hasPermission() && notifications.areNotificationsEnabled() &&
                channels.none { notifications.getNotificationChannel(it)?.importance == NotificationManager.IMPORTANCE_NONE }
            ) { "Notifications blocked. Check system health." }
        }
    }

    private suspend fun start(scenario: Scenario, seconds: Int, elapsed: Int, liveUpdatesEnabled: Boolean) {
        val duration = when (scenario) {
            Scenario.BACKGROUND -> 120
            Scenario.START -> 30
            else -> seconds
        }
        val offset = if (scenario == Scenario.LIVE) elapsed.coerceIn(0, duration - 1) else 0
        val run = DebugRun(scenario, System.currentTimeMillis() / 1000 + duration - offset, duration)
        runSuspendCatching { launchTest(run, liveUpdatesEnabled) }.getOrElse { failure ->
            val pending = cleanUp()
            if (pending.isNotEmpty()) error("Retry reset · " + pending.joinToString())
            throw failure
        }
        prefs.edit().putString("scenario", scenario.name).putLong("start", run.start)
            .putInt("duration", duration).apply()
    }

    private suspend fun cleanUp(): List<String> {
        prefs.edit().clear().apply()
        return resetTests(
            "scheduled alerts" to { scheduler.testReminder(null) },
            "live preview" to {
                context.startService(Intent(context, LiveContestService::class.java).apply {
                    action = LiveContestService.ACTION_CANCEL
                    putExtra(LiveContestService.EXTRA_CONTEST_ID, LIVE_ID)
                })
            },
            "preview alerts" to { manager.cancelAllForContest(LIVE_ID) },
            "widget" to { ContestWidgetSchedule.restore(context) }
        )
    }

    private suspend fun launchTest(run: DebugRun, liveUpdatesEnabled: Boolean) {
        run.scenario.rounds?.let { ContestWidgetSchedule.simulate(context, it, run.start) }
        when (run.scenario) {
            Scenario.BACKGROUND, Scenario.START -> scheduler.testReminder(run.start)
            Scenario.LIVE, Scenario.FULL -> startLive(run, liveUpdatesEnabled)
            else -> Unit
        }
    }

    private fun startLive(run: DebugRun, liveUpdatesEnabled: Boolean) {
        val startMillis = run.start * 1000L
        val alertStartMillis = startMillis - run.duration * 1000L
        val intent = Intent(context, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_START
            putExtra(LiveContestService.EXTRA_CONTEST_ID, LIVE_ID)
            putExtra(LiveContestService.EXTRA_CONTEST_NAME, "Test round 1 (simulated)")
            putExtra(LiveContestService.EXTRA_PLATFORM_NAME, "AtCoder")
            putExtra(LiveContestService.EXTRA_START_TIME_SECONDS, startMillis / 1000L)
            putExtra(LiveContestService.EXTRA_START_TIME_MILLIS, startMillis)
            putExtra(LiveContestService.EXTRA_ALERT_START_MILLIS, alertStartMillis)
            putExtra(LiveContestService.EXTRA_REGISTER_URL, "https://atcoder.jp/contests")
            putExtra(LiveContestService.EXTRA_CONTEST_PAGE_URL, "https://atcoder.jp/contests")
            putExtra(LiveContestService.EXTRA_IS_DEBUG_TEST, true)
            putExtra(LiveContestService.EXTRA_LIVE_UPDATES_ENABLED, liveUpdatesEnabled)
        }
        ContextCompat.startForegroundService(context, intent)
    }
}

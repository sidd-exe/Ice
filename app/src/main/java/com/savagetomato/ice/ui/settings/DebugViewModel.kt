package com.savagetomato.ice.ui.settings

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.domain.model.ContestPreview
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.notification.IceNotificationManager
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
        val window = if (now < start) duration.toLong() else ContestPreview.INTERVAL_SECONDS
        return (1f - secondsLeft(now).toFloat() / window.coerceAtLeast(1L)).coerceIn(0f, 1f)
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

internal enum class HealthLevel { OK, WARN, BLOCKED }

internal data class HealthCheck(
    val label: String,
    val value: String,
    val level: HealthLevel
)

internal data class DebugState(
    val run: DebugRun? = null,
    val busy: Boolean = false,
    val status: String = "Ready to test",
    val isError: Boolean = false,
    val healthSummary: String = "Checking permissions…",
    val health: String = "",
    val healthChecks: List<HealthCheck> = emptyList(),
    val hasContestWidget: Boolean = false,
    val notificationsReady: Boolean = false,
    val exactAlarmsReady: Boolean = false,
    val batteryExempt: Boolean = false,
    val reminderCount: Int = 0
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
            val report = runSuspendCatching { healthReport() }.getOrElse {
                HealthSnapshot(
                    summary = "Health check unavailable",
                    text = it.message ?: "Try again",
                    checks = emptyList(),
                    hasWidget = false,
                    notificationsReady = false,
                    exactAlarmsReady = false,
                    batteryExempt = false,
                    reminderCount = 0
                )
            }
            state.update {
                it.copy(
                    healthSummary = report.summary,
                    health = report.text,
                    healthChecks = report.checks,
                    hasContestWidget = report.hasWidget,
                    notificationsReady = report.notificationsReady,
                    exactAlarmsReady = report.exactAlarmsReady,
                    batteryExempt = report.batteryExempt,
                    reminderCount = report.reminderCount
                )
            }
        }
    }

    private data class HealthSnapshot(
        val summary: String,
        val text: String,
        val checks: List<HealthCheck>,
        val hasWidget: Boolean,
        val notificationsReady: Boolean,
        val exactAlarmsReady: Boolean,
        val batteryExempt: Boolean,
        val reminderCount: Int
    )

    private suspend fun healthReport(): HealthSnapshot {
        fun channelStatus(id: String): Pair<String, HealthLevel> =
            when (notifications.getNotificationChannel(id)?.importance) {
                null -> "Not created yet" to HealthLevel.OK
                NotificationManager.IMPORTANCE_NONE -> "Blocked" to HealthLevel.BLOCKED
                else -> "Enabled" to HealthLevel.OK
            }
        val exact = context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        val restricted = context.getSystemService(ActivityManager::class.java)?.isBackgroundRestricted == true
        val exempt = context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
        val allowed = notifications.areNotificationsEnabled()
        val countdownChannel = channelStatus(IceNotificationManager.CHANNEL_LIVE_COUNTDOWN)
        val startedChannel = channelStatus(IceNotificationManager.CHANNEL_CONTEST_STARTED)
        val reminders = scheduler.reminderCount()
        val hasWidget = WidgetUpdates.hasContestWidget(context)
        val permission = if (allowed) "Notifications allowed" else "Notifications blocked"
        val alarm = if (exact) "Exact alarms on" else "Exact alarms off"
        val notificationsReady = allowed &&
            countdownChannel.second != HealthLevel.BLOCKED &&
            startedChannel.second != HealthLevel.BLOCKED
        val checks = listOf(
            HealthCheck("Notifications", if (allowed) "Allowed" else "Blocked", if (allowed) HealthLevel.OK else HealthLevel.BLOCKED),
            HealthCheck("Countdown channel", countdownChannel.first, countdownChannel.second),
            HealthCheck("Start alert channel", startedChannel.first, startedChannel.second),
            HealthCheck("Exact alarms", if (exact) "Allowed" else "Off · may delay", if (exact) HealthLevel.OK else HealthLevel.WARN),
            HealthCheck("Background activity", if (restricted) "Restricted" else "Allowed", if (restricted) HealthLevel.WARN else HealthLevel.OK),
            HealthCheck("Battery optimization", if (exempt) "Exempt" else "Optimized", if (exempt) HealthLevel.OK else HealthLevel.WARN),
            HealthCheck("Next Up widget", if (hasWidget) "Placed" else "Not placed", if (hasWidget) HealthLevel.OK else HealthLevel.WARN),
            HealthCheck("Saved reminders", reminders.toString(), HealthLevel.OK)
        )
        val text = listOf(
            permission,
            "Countdown: ${countdownChannel.first}",
            "Contest start: ${startedChannel.first}",
            "Exact alarms: ${if (exact) "Allowed" else "Off · delivery may be delayed"}",
            "Background activity: ${if (restricted) "Restricted" else "Allowed"}",
            "Battery optimization: ${if (exempt) "Off" else "On"}",
            "Upcoming saved reminders: $reminders"
        ).joinToString("\n")
        return HealthSnapshot(
            summary = "$permission · $alarm",
            text = text,
            checks = checks,
            hasWidget = hasWidget,
            notificationsReady = notificationsReady,
            exactAlarmsReady = exact,
            batteryExempt = exempt,
            reminderCount = reminders
        )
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
            state.update {
                it.copy(
                    busy = false,
                    status = status,
                    isError = result.isFailure,
                    run = savedRun()
                )
            }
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
            "widget" to { ContestWidgetSchedule.restore(context) }
        )
    }

    private suspend fun launchTest(run: DebugRun, liveUpdatesEnabled: Boolean) {
        run.scenario.rounds?.let { ContestWidgetSchedule.simulate(context, it, run.start) }
        when (run.scenario) {
            Scenario.BACKGROUND, Scenario.START -> scheduler.testReminder(run.start)
            Scenario.LIVE, Scenario.FULL -> scheduler.testReminder(run.start, immediatePromotion = liveUpdatesEnabled)
            else -> Unit
        }
    }
}

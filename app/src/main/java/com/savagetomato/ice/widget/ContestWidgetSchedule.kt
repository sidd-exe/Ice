package com.savagetomato.ice.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.notification.NotificationScheduleReceiver
import java.util.concurrent.TimeUnit

internal object ContestWidgetSchedule {
    const val ACTION = "com.savagetomato.ice.WIDGET_ROLLOVER"
    const val HANDOFF_MS = 5_000L
    private const val PREVIEW = "widget_preview"

    // A launcher Chronometer has no stop-at-zero option. Only start it when
    // we can arrange a handoff to the local start time before it expires.
    fun schedule(context: Context, boundary: Long): Boolean {
        val target = boundary * 1000L
        val delay = (target - System.currentTimeMillis()).coerceAtLeast(0)
        WorkManager.getInstance(context).enqueueUniqueWork(
            "ice-widget-boundary-$boundary", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ContestWidgetRolloverWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        )
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return false
        if (!alarms.canScheduleExactAlarms() || delay == 0L) return false
        val intent = Intent(context, NotificationScheduleReceiver::class.java).setAction(ACTION)
        fun alarm(code: Int, at: Long) {
            val action = PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_IMMUTABLE)
            // Do not wake a sleeping phone or consume idle quota needed by reminders.
            alarms.setExact(AlarmManager.RTC, at, action)
        }
        return try {
            alarm(0, target)
            if (delay <= HANDOFF_MS) return false
            alarm(1, target - HANDOFF_MS)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    suspend fun simulate(context: Context, count: Int?) {
        val editor = context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE).edit().clear()
        if (count != null) editor.putInt("count", count).putLong("since", System.currentTimeMillis() / 1000)
        editor.apply()
        WidgetUpdates.refreshNextContest(context)
    }

    fun preview(context: Context, now: Long): Pair<List<Contest>, Long>? {
        val prefs = context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE)
        val count = prefs.getInt("count", -1)
        if (count !in 0..2) return null
        val since = prefs.getLong("since", 0)
        val end = since + (count + 1) * 30L
        if (now !in since until end) {
            prefs.edit().clear().apply()
            return null
        }
        return List(count) { index ->
            Contest("preview_$index", Platform.ATCODER, "Test round ${index + 1} (simulated)",
                since + (index + 1) * 30L, 3600, "https://atcoder.jp/contests/")
        } to end
    }
}

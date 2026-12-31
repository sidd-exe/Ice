package com.savagetomato.ice.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.await
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.ContestPreview
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.notification.NotificationScheduleReceiver
import java.util.concurrent.TimeUnit

internal object ContestWidgetSchedule {
    const val ACTION = "com.savagetomato.ice.WIDGET_ROLLOVER"
    const val HANDOFF_MS = 5_000L
    private const val PREVIEW = "widget_preview"

    // A null label delegates long countdowns to the launcher. During the final
    // seconds publish bounded text so a late rollover cannot tick below zero.
    fun finalLabel(remainingMs: Long): String? {
        if (remainingMs > HANDOFF_MS) return null
        val seconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
        return "00:00:" + seconds.toString().padStart(2, '0')
    }

    private const val TEST_WORK = "ice-widget-preview"
    private const val TEST_ALARM = 100

    private fun alarmIntent(context: Context, code: Int) = PendingIntent.getBroadcast(
        context, code, Intent(context, NotificationScheduleReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(context: Context, boundary: Long, preview: Boolean) {
        if (preview && !context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE).contains("count")) return
        val target = boundary * 1000L
        val delay = target - System.currentTimeMillis()
        if (delay <= 0L) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            if (preview) "$TEST_WORK-$boundary" else "ice-widget-boundary-$boundary", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ContestWidgetRolloverWorker>()
                .apply { if (preview) addTag(TEST_WORK) }
                .setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        )
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        fun alarm(code: Int, at: Long) {
            val action = alarmIntent(context, if (preview) TEST_ALARM + code else code)
            if (alarms.canScheduleExactAlarms()) {
                try {
                    alarms.setExact(AlarmManager.RTC, at, action)
                    return
                } catch (_: SecurityException) {
                    // Access changed after the check. Keep the inexact fallback.
                }
            }
            alarms.set(AlarmManager.RTC, at, action)
        }
        try {
            alarm(0, target)
            // Give an inexact alarm extra time to start a short Glance session.
            val lead = if (alarms.canScheduleExactAlarms()) HANDOFF_MS else 25_000L
            if (delay > lead) alarm(1, target - lead)
        } catch (_: IllegalStateException) {
            // The system alarm limit was reached. WorkManager still covers rollover.
        }
    }

    suspend fun simulate(context: Context, count: Int, firstStart: Long) {
        context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE).edit()
            .putInt("count", count).putLong("first", firstStart).apply()
        WidgetUpdates.refreshNextContest(context)
    }

    suspend fun restore(context: Context) {
        context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE).edit().clear().apply()
        try {
            val alarms = context.getSystemService(AlarmManager::class.java)
            for (code in TEST_ALARM..TEST_ALARM + 1) alarms?.cancel(alarmIntent(context, code))
            WorkManager.getInstance(context).cancelAllWorkByTag(TEST_WORK).await()
        } finally {
            WidgetUpdates.refreshNextContest(context)
        }
    }

    fun preview(context: Context, now: Long): Pair<List<Contest>, Long>? {
        val prefs = context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE)
        val count = prefs.getInt("count", -1)
        if (count !in 0..2) return null
        val first = prefs.getLong("first", prefs.getLong("since", 0) + 30L)
        val timeline = ContestPreview(first, count)
        if (now >= timeline.end) {
            prefs.edit().clear().apply()
            return null
        }
        return List(count) { index ->
            Contest("preview_$index", Platform.ATCODER, "Test round ${index + 1} (simulated)",
                timeline.start(index), 3600, "https://atcoder.jp/contests/")
        } to timeline.end
    }
}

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
    private const val PREVIEW = "widget_preview"

    private const val TEST_WORK = "ice-widget-preview"
    private const val TEST_ALARM = 100

    private fun alarmIntent(context: Context, code: Int) = PendingIntent.getBroadcast(
        context, code, Intent(context, NotificationScheduleReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(context: Context, boundary: Long, preview: Boolean) {
        if (preview && !context.getSharedPreferences(PREVIEW, Context.MODE_PRIVATE).contains("count")) return
        val target = boundary * 1000L
        val now = System.currentTimeMillis()
        val delay = target - now
        if (delay <= 0L) return
        WorkManager.getInstance(context).enqueueUniqueWork(
            if (preview) "$TEST_WORK-$boundary" else "ice-widget-boundary-$boundary", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ContestWidgetRolloverWorker>()
                .apply { if (preview) addTag(TEST_WORK) }
                .setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        )
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        // A widget alone should not wake the phone or consume the reminder's idle quota.
        val action = alarmIntent(context, if (preview) TEST_ALARM else 0)
        try {
            if (alarms.canScheduleExactAlarms()) {
                try {
                    alarms.setExact(AlarmManager.RTC, target, action)
                    return
                } catch (_: SecurityException) {
                    // Exact access can change between the check and scheduling.
                }
            }
            alarms.set(AlarmManager.RTC, target, action)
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
            alarms?.cancel(alarmIntent(context, TEST_ALARM))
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

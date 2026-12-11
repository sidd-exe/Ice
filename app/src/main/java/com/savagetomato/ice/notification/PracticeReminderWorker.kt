package com.savagetomato.ice.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.data.local.PracticeQueueEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Type 6: Daily Practice Reminder Worker.
 * Checks user settings, selected ISO weekdays (1..7), and whether today's practice target
 * has already been met before posting a reminder
 * notification and scheduling the next run.
 */
class PracticeReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? IceApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsDataStore.getSettings()
        val scheduler = ContestNotificationScheduler(applicationContext)

        if (!settings.practiceReminderEnabled || settings.practiceReminderDays.isEmpty()) {
            scheduler.cancelPracticeReminder()
            return Result.success()
        }

        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val today = now.toLocalDate()
        val todayIsoDay = today.dayOfWeek.value

        if (todayIsoDay in settings.practiceReminderDays) {
            val todayStr = today.toString()
            val db = container.database
            val queueItems = db.practiceQueueDao().getByDate(todayStr)
            val allHistory = db.practiceHistoryDao().getAll()
            val todayHistoryCount = allHistory.count { it.completedDate == todayStr }
            val targetCount = settings.practiceQuestionCount.coerceAtLeast(1)

            if (!shouldSkipPracticeReminder(
                    queueItems = queueItems,
                    todayHistoryCount = todayHistoryCount,
                    targetCount = targetCount,

                )
            ) {
                val remainingCount = if (queueItems.isNotEmpty()) {
                    queueItems.count { !it.verified }
                } else {
                    (targetCount - todayHistoryCount).coerceAtLeast(1)
                }

                val completedDates = allHistory
                    .mapNotNull { runCatching { LocalDate.parse(it.completedDate) }.getOrNull() }
                    .toSet()
                val streakDays = calculatePracticeStreak(completedDates, today)

                IceNotificationManager(applicationContext).showPracticeReminderNotification(
                    remainingCount = remainingCount,
                    streakDays = streakDays
                )
            }
        }

        scheduler.reschedulePracticeReminder(settings, now)
        return Result.success()
    }

}

internal fun shouldSkipPracticeReminder(
    queueItems: List<PracticeQueueEntity>,
    todayHistoryCount: Int,
    targetCount: Int,
): Boolean {
    if (todayHistoryCount >= targetCount) return true
    if (queueItems.isNotEmpty() && queueItems.all { it.verified }) return true
    return false
}

internal fun calculatePracticeStreak(
    completedDates: Set<LocalDate>,
    today: LocalDate
): Int {
    if (completedDates.isEmpty()) return 0
    var cursor = if (today in completedDates) today else today.minusDays(1)
    var streak = 0
    while (cursor in completedDates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

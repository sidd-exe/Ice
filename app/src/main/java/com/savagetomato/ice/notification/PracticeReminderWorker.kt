package com.savagetomato.ice.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.data.local.PracticeHistoryDao
import com.savagetomato.ice.data.local.PracticeQueueDao
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.SettingsDataStore
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Type 6: Daily Practice Reminder Worker.
 * Checks user settings, selected ISO weekdays (1..7), and whether today's practice target
 * has already been met before posting a reminder
 * notification and scheduling the next run.
 */
@HiltWorker
class PracticeReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val practiceQueueDao: PracticeQueueDao,
    private val practiceHistoryDao: PracticeHistoryDao,
    private val settingsDataStore: SettingsDataStore,
    private val scheduler: ContestNotificationScheduler,
    private val notifications: IceNotificationManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runBackgroundWork {
        val settings = settingsDataStore.getSettings()

        if (!settings.practiceReminderEnabled || settings.practiceReminderDays.isEmpty()) {
            return@runBackgroundWork Result.success()
        }

        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        scheduler.reschedulePracticeReminder(settings, now)
        if (!inputData.matchesReminderOccurrence(now, settings.practiceReminderHour, settings.practiceReminderMinute)) {
            return@runBackgroundWork Result.success()
        }
        val today = now.toLocalDate()
        val todayIsoDay = today.dayOfWeek.value

        if (todayIsoDay in settings.practiceReminderDays) {
            val todayStr = today.toString()
            val queueItems = practiceQueueDao.getByDate(todayStr)
            val todayHistoryCount = practiceHistoryDao.countByDate(todayStr)
            val targetCount = settings.practiceQuestionCount.coerceAtLeast(1)

            if (!shouldSkipPracticeReminder(
                    queueItems = queueItems,
                    todayHistoryCount = todayHistoryCount,
                    targetCount = targetCount
                )
            ) {
                val remainingCount = if (queueItems.isNotEmpty()) {
                    queueItems.count { !it.verified }
                } else {
                    (targetCount - todayHistoryCount).coerceAtLeast(1)
                }

                val completedDates = practiceHistoryDao.getCompletedDates()
                    .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
                    .toSet()
                val streakDays = calculatePracticeStreak(completedDates, today)

                notifications.showPracticeReminderNotification(
                    remainingCount = remainingCount,
                    streakDays = streakDays,
                    day = today.toEpochDay()
                )
            }
        }

        Result.success()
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

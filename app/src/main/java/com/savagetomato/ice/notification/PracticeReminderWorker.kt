package com.savagetomato.ice.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.practice.ContestProgressionResolver
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Type 6: Daily Practice Reminder Worker.
 * Checks user settings, selected ISO weekdays (1..7), and whether today's practice target
 * (for either Smart Mix or Contest Ladder) has already been met before posting a reminder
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

            val ladderRemainingCount = if (settings.practiceSourceMode == PracticeSourceMode.CONTEST_ORDER) {
                computeContestLadderRemainingCount(container, settings, allHistory, queueItems)
            } else {
                0
            }

            if (!shouldSkipPracticeReminder(
                    queueItems = queueItems,
                    todayHistoryCount = todayHistoryCount,
                    targetCount = targetCount,
                    sourceMode = settings.practiceSourceMode,
                    ladderRemainingCount = ladderRemainingCount
                )
            ) {
                val remainingCount = if (settings.practiceSourceMode == PracticeSourceMode.CONTEST_ORDER) {
                    ladderRemainingCount.coerceAtLeast(1)
                } else if (queueItems.isNotEmpty()) {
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

    private suspend fun computeContestLadderRemainingCount(
        container: com.savagetomato.ice.di.AppContainer,
        settings: com.savagetomato.ice.domain.model.UserSettings,
        allHistory: List<com.savagetomato.ice.data.local.PracticeHistoryEntity>,
        queueItems: List<PracticeQueueEntity>
    ): Int {
        val ladderPrefs = settings.contestLadder
        val activeCategory = ladderPrefs.activeCategory
            ?.takeIf { it in ladderPrefs.selectedCategories }
            ?: ladderPrefs.selectedCategories.firstOrNull()
            ?: return 0

        val db = container.database
        val contests = db.catalogContestDao().getAll()
        val problemsByContest = db.catalogProblemDao().getAll().groupBy { it.contestId }
        val solvedFromDb = db.solvedProblemDao().observeAll().first().mapTo(HashSet()) { it.id }
        val cfParticipated = container.settingsDataStore.cfParticipatedContestIdsFlow.first()
        val ratings = db.ratingPointDao().getAll()

        val solvedIds = buildSet(solvedFromDb.size + allHistory.size + queueItems.size) {
            addAll(solvedFromDb)
            allHistory.forEach { add(it.problemId) }
            queueItems.filter { it.verified }.forEach { add(it.problemId) }
        }
        val participatedIds = buildSet(ratings.size * 2 + cfParticipated.size * 2) {
            ratings.forEach { point ->
                add(point.contestId)
                val prefix = if (point.platform == Platform.CODEFORCES.name) "cf_" else "ac_"
                add("$prefix${point.contestId}")
            }
            cfParticipated.forEach { cid ->
                add(cid)
                add("cf_$cid")
            }
        }

        val cursor = ladderPrefs.categoryCursors[activeCategory] ?: ContestCategoryCursor()
        val progression = ContestProgressionResolver.resolveActiveContest(
            contests = contests,
            problemsByContestId = problemsByContest,
            category = activeCategory,
            cursor = cursor,
            solvedProblemIds = solvedIds,
            participatedContestIds = participatedIds,
            participatedPolicy = ladderPrefs.participatedPolicy,
            partiallySolvedPolicy = ladderPrefs.partiallySolvedPolicy,
            hideSolvedProblems = ladderPrefs.hideSolvedInContestLadder
        ) ?: return 0

        return progression.visibleProblems.count { it.id !in solvedIds }
    }
}

internal fun shouldSkipPracticeReminder(
    queueItems: List<PracticeQueueEntity>,
    todayHistoryCount: Int,
    targetCount: Int,
    sourceMode: PracticeSourceMode = PracticeSourceMode.RANDOM_UNSOLVED,
    ladderRemainingCount: Int = 0
): Boolean {
    if (sourceMode == PracticeSourceMode.CONTEST_ORDER) {
        if (todayHistoryCount >= 1) return true
        if (ladderRemainingCount <= 0) return true
        return false
    }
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

package com.savagetomato.ice

import android.app.Notification
import android.content.Context
import com.savagetomato.ice.notification.TEST_ID
import com.savagetomato.ice.notification.testContest
import android.Manifest
import android.app.AlarmManager
import com.savagetomato.ice.notification.ContestAlarmScheduler
import org.robolectric.shadows.ShadowAlarmManager
import android.app.Application
import android.app.NotificationManager
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.notification.ContestAlert
import com.savagetomato.ice.notification.IceNotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, manifest = Config.NONE)
class NotificationDeliveryTest {
    private val app = RuntimeEnvironment.getApplication()
    private val manager = IceNotificationManager(app)
    private val system = checkNotNull(app.getSystemService(NotificationManager::class.java))
    private val contest = Contest(
        id = "cf_42", platform = Platform.CODEFORCES, name = "Round",
        startTimeSeconds = System.currentTimeMillis() / 1000 + 600,
        durationSeconds = 7200, registerUrl = "", isReminderScheduled = true
    )

    @Test
    fun livePreviewIncludesProgressWithEitherStyle() {
        for (promote in listOf(false, true)) {
            val notification = manager.buildLiveCountdownNotification(
                "preview", "AtCoder", "Round", "", "", System.currentTimeMillis() + 30_000,
                60_000, 30_000, 30_000, promote
            )
            assertEquals(500, notification.extras.getInt(Notification.EXTRA_PROGRESS))
            assertEquals(1000, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        }
    }

    @Test
    fun scheduledProgressAdvancesAndResetRejectsLateUpdates() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val start = System.currentTimeMillis() / 1000 + 30
        val prefs = app.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE)
        prefs.edit().putLong("start", start).apply()
        fun post() = manager.postBelledReminder(testContest(start), start * 1000 - 60_000, 1, true, false)
        post()
        assertTrue(manager.updateTestProgress(start, false))
        val progress = system.activeNotifications.single().notification.extras.getInt(Notification.EXTRA_PROGRESS)
        assertTrue(progress in 500..550)
        prefs.edit().clear().apply()
        manager.cancelAllForContest(TEST_ID)
        assertFalse(manager.updateTestProgress(start, false))
        post()
        assertTrue(system.activeNotifications.isEmpty())
    }

    @Test
    fun exactAccessKeepsSeparateLeadAndStartAlarms() {
        val alarms = shadowOf(checkNotNull(app.getSystemService(AlarmManager::class.java)))
        val scheduler = ContestAlarmScheduler(app)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val start = contest.startTimeSeconds * 1000
        scheduler.schedule(ContestAlert.BELLED, contest, start - 300_000, 5)
        scheduler.schedule(ContestAlert.STARTED, contest, start)
        assertEquals(2, alarms.scheduledAlarms.size)
        assertTrue(alarms.scheduledAlarms.all { it.isAllowWhileIdle && it.windowLengthMs == 0L })
    }

    @Test
    fun bellSurvivesDeniedExactAccessAndCanBeCancelled() {
        val alarms = shadowOf(checkNotNull(app.getSystemService(AlarmManager::class.java)))
        val scheduler = ContestAlarmScheduler(app)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        scheduler.schedule(ContestAlert.BELLED, contest, System.currentTimeMillis() + 60_000, 5)
        val alarm = alarms.scheduledAlarms.single()
        assertTrue(alarm.isAllowWhileIdle)
        assertTrue(alarm.windowLengthMs != 0L)
        scheduler.cancel(ContestAlert.BELLED, contest.id)
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test
    fun deniedPostDoesNotConsumeReminderAndFallbackDoesNotResurrectDismissedAlert() {
        val id = IceNotificationManager.liveNotificationId(contest.id)
        fun post() = manager.postBelledReminder(contest, System.currentTimeMillis(), 30, false, false)
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        post()
        assertFalse(manager.wasContestAlertPosted(ContestAlert.BELLED, contest))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        post()
        assertEquals(id, system.activeNotifications.single().id)
        system.cancel(id)
        IceNotificationManager(app).postBelledReminder(contest, System.currentTimeMillis(), 30, false, false)
        assertTrue(system.activeNotifications.isEmpty())
    }

    @Test
    fun startReplacesCountdownAndPostponedContestHasSeparateDeliveryIdentity() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager.postBelledReminder(contest, System.currentTimeMillis(), 30, true, false)
        assertTrue(system.activeNotifications.single().notification.timeoutAfter > 0)
        manager.postContestStartedAlert(contest.id, "Codeforces", contest.name, "", contest.startTimeSeconds)
        assertEquals(IceNotificationManager.startedNotificationId(contest.id), system.activeNotifications.single().id)
        assertFalse(manager.wasContestAlertPosted(
            ContestAlert.STARTED, contest.copy(startTimeSeconds = contest.startTimeSeconds + 3600)
        ))
    }
}

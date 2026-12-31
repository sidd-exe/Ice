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
    fun nativeCountdownUsesAbsoluteStartAndTimeoutWithEitherPromotionSetting() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        for (promote in listOf(false, true)) {
            val round = contest.copy(id = "round_$promote")
            val start = round.startTimeSeconds * 1000L
            manager.postBelledReminder(round, start - 30_000L, true, promote)
            val alert = system.activeNotifications.single().notification
            assertEquals(start, alert.`when`)
            assertEquals(30_000L, alert.timeoutAfter)
            assertTrue(alert.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
            assertTrue(alert.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
            assertEquals(0, alert.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
            manager.cancelAllForContest(round.id)
        }
    }

    @Test
    fun disablingCountdownKeepsAnExpiringPlainReminder() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager.postBelledReminder(contest, contest.startTimeSeconds * 1000L - 15_000, false, true)
        val alert = system.activeNotifications.single().notification
        assertFalse(alert.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertEquals(Notification.CATEGORY_REMINDER, alert.category)
        assertEquals(15_000L, alert.timeoutAfter)
    }

    @Test
    fun expiredAlertsAreSkippedAndResetBlocksLateTestDelivery() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager.postBelledReminder(contest, contest.startTimeSeconds * 1000L + 26_000, true, false)
        assertTrue(system.activeNotifications.isEmpty())
        val start = System.currentTimeMillis() / 1000 + 30
        val prefs = app.getSharedPreferences(TEST_ID, Context.MODE_PRIVATE)
        prefs.edit().putLong("start", start).apply()
        fun post() = manager.postBelledReminder(testContest(start), start * 1000 - 30_000, true, false)
        post()
        assertTrue(system.activeNotifications.single().notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        prefs.edit().clear().apply()
        manager.cancelAllForContest(TEST_ID)
        manager.clearBellDelivery(testContest(start))
        post()
        manager.postContestStartedAlert(TEST_ID, "AtCoder", "Test", "", start)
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
        fun post() = manager.postBelledReminder(contest, System.currentTimeMillis(), false, false)
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        post()
        assertFalse(manager.wasContestAlertPosted(ContestAlert.BELLED, contest))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        post()
        assertEquals(id, system.activeNotifications.single().id)
        system.cancel(id)
        IceNotificationManager(app).postBelledReminder(contest, System.currentTimeMillis(), false, false)
        assertTrue(system.activeNotifications.isEmpty())
    }

    @Test
    fun startReplacesCountdownAndPostponedContestHasSeparateDeliveryIdentity() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager.postBelledReminder(contest, System.currentTimeMillis(), true, false)
        val alert = system.activeNotifications.single().notification
        assertTrue(alert.timeoutAfter > 0)
        assertTrue(alert.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        manager.postContestStartedAlert(contest.id, "Codeforces", contest.name, "", contest.startTimeSeconds)
        assertEquals(IceNotificationManager.startedNotificationId(contest.id), system.activeNotifications.single().id)
        assertFalse(manager.wasContestAlertPosted(
            ContestAlert.STARTED, contest.copy(startTimeSeconds = contest.startTimeSeconds + 3600)
        ))
    }
}

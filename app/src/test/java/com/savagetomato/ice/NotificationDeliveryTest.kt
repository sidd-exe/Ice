package com.savagetomato.ice

import android.Manifest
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

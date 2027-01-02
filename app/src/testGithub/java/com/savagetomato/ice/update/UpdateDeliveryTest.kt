package com.savagetomato.ice.update

import com.savagetomato.ice.ui.settings.OPEN_UPDATE
import android.Manifest
import android.app.Application
import android.app.NotificationManager
import com.savagetomato.ice.diagnostics.CrashReports
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, manifest = Config.NONE)
class UpdateDeliveryTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test fun permissionAndTerminalNotifications() {
        val system = requireNotNull(app.getSystemService(NotificationManager::class.java))
        val alerts = UpdateNotifications(app)
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        alerts.available("1.0.0")
        assertTrue(system.activeNotifications.isEmpty())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        alerts.available("1.0.0")
        alerts.failed("Interrupted")
        assertEquals("Interrupted", system.activeNotifications.single().notification.extras.getString("android.text"))
        alerts.ready("1.0.0")
        val posted = system.activeNotifications.single().notification
        assertEquals("ice_app_updates", posted.channelId)
        assertEquals(OPEN_UPDATE, shadowOf(posted.contentIntent).savedIntent.action)
        alerts.clear()
        assertTrue(system.activeNotifications.isEmpty())
    }

    @Test fun freshReportIsPresentedOnceAndCanBeDeletedIndividually() = runBlocking {
        val dir = File(app.noBackupFilesDir, "crashes").apply { mkdirs() }
        val now = System.currentTimeMillis()
        File(dir, "${now - 8 * 86400_000L}.new").writeText("expired")
        File(dir, "${now - 10}.txt").writeText("existing")
        File(dir, "$now.new").writeText("latest")
        val visible = CrashReports.load(app)
        assertEquals(listOf("latest", "existing"), visible.map { it.text })
        assertTrue(visible.first().fresh)
        assertFalse(CrashReports.load(app).any { it.fresh })
        assertTrue(CrashReports.delete(app, visible.first()))
        assertEquals("existing", CrashReports.load(app).single().text)
        assertTrue(CrashReports.load(app, clear = true).isEmpty())
    }
}

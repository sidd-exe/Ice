package com.savagetomato.ice.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.work.WorkManager
import com.savagetomato.ice.MainActivity
import com.savagetomato.ice.R
import java.util.UUID

internal const val OPEN_UPDATE = "com.savagetomato.ice.OPEN_UPDATE"

internal class UpdateNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val channel = "ice_app_updates"
    private val status = "ice-update-status"

    fun enabled(): Boolean = manager != null && manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE

    fun clear() = manager?.cancel(status, 1)
    fun stop(id: UUID) = manager?.cancel(id.toString(), 1)

    fun available(version: String) = post("Ice $version is available", "Tap to read what’s new.")
    fun ready(version: String) = post("Ice $version is ready", "Download verified. Tap to review and install.")
    fun failed(message: String) = post("Ice update failed", message)
    fun retry(version: String) = post("Ice $version · Waiting to retry", "Download interrupted. Ice will retry automatically.", silent = true)

    fun progress(id: UUID, version: String, percent: Int) {
        val message = when (percent) {
            100 -> "Verifying download…"
            else -> "Downloading · $percent%"
        }
        post("Ice $version", message, id, percent)
    }

    private fun post(title: String, message: String, id: UUID? = null, percent: Int = 0, silent: Boolean = false) {
        if (manager == null || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED || !enabled()) return
        // Notification access may be revoked during a transfer. The APK remains usable in-app.
        try {
            if (manager.getNotificationChannel(channel) == null) {
                manager.createNotificationChannel(NotificationChannel(channel, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).setAction(OPEN_UPDATE)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_ice)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(open)
                .setOnlyAlertOnce(true)
                .setAutoCancel(id == null)
            if (silent) builder.setSilent(true)
            if (id != null) {
                builder.setSilent(true).setOngoing(true).setCategory(NotificationCompat.CATEGORY_PROGRESS)
                    .setProgress(100, percent.coerceAtLeast(0), percent !in 0..99)
                    .addAction(0, "Cancel", WorkManager.getInstance(context).createCancelPendingIntent(id))
            }
            manager.notify(id?.toString() ?: status, 1, builder.build())
        } catch (_: SecurityException) {
            // Android notification controls take precedence.
        }
    }
}

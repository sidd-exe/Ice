package com.savagetomato.ice.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.savagetomato.ice.domain.model.Contest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ContestAlarmScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    private val alarms get() = context.getSystemService(AlarmManager::class.java)

    internal fun schedule(alert: ContestAlert, contest: Contest, triggerMillis: Long, leadMinutes: Long = 0L) {
        val manager = alarms ?: return
        if (triggerMillis <= System.currentTimeMillis()) return
        val intent = alertIntent(alert, contest.id)
            .putExtra(ContestNotificationScheduler.KEY_START_SECONDS, contest.startTimeSeconds)
            .putExtra(ContestNotificationScheduler.KEY_LEAD_MINUTES, leadMinutes)
        val action = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        try {
            if (manager.canScheduleExactAlarms()) {
                try {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, action)
                    return
                } catch (_: SecurityException) {
                    // Access can be revoked between the check and the binder call.
                }
            }
            if (alert == ContestAlert.BELLED || alert == ContestAlert.STARTED) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, action)
            }
        } catch (error: SecurityException) {
            Log.i("IceNotifications", "Alarm unavailable; using scheduled work", error)
        } catch (error: IllegalStateException) {
            // Android may reject additional alarms when the per-app quota is exhausted.
            Log.w("IceNotifications", "Alarm scheduling rejected; using scheduled work", error)
        }
    }

    internal fun cancel(alert: ContestAlert, contestId: String) {
        val action = PendingIntent.getBroadcast(
            context, 0, alertIntent(alert, contestId), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        ) ?: return
        alarms?.cancel(action)
        action.cancel()
    }

    private fun alertIntent(alert: ContestAlert, contestId: String) =
        Intent(context, NotificationScheduleReceiver::class.java)
            .setAction(NotificationScheduleReceiver.ACTION_CONTEST_ALARM)
            .setData(Uri.Builder().scheme("ice").authority("contest-alert")
                .appendPath(alert.name).appendPath(contestId).build())
}

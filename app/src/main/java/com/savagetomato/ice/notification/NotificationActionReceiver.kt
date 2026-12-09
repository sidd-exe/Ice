package com.savagetomato.ice.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.savagetomato.ice.IceApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND_ME) return
        val contestId = intent.getStringExtra(EXTRA_CONTEST_ID).orEmpty()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        if (contestId.isBlank()) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? IceApplication
        val notifManager = IceNotificationManager(context.applicationContext)
        if (notificationId != 0) {
            notifManager.cancelNotification(notificationId)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = app?.container ?: return@launch
                val repository = container.repository
                repository.setContestReminder(contestId, true)
                val contest = repository.getCachedContestById(contestId) ?: return@launch
                val settings = container.settingsDataStore.getSettings()
                ContestNotificationScheduler(context.applicationContext)
                    .scheduleBelledContest(contest, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND_ME = "com.savagetomato.ice.notification.ACTION_REMIND_ME"
        const val EXTRA_CONTEST_ID = "extra_contest_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

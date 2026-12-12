package com.savagetomato.ice.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {
    @Inject lateinit var repository: IceRepository
    @Inject lateinit var scheduler: ContestNotificationScheduler
    @Inject lateinit var notifications: IceNotificationManager
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND_ME) return
        val contestId = intent.getStringExtra(EXTRA_CONTEST_ID).orEmpty()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        if (contestId.isBlank()) return

        if (notificationId != 0) {
            notifications.cancelNotification(notificationId)
        }

        val pendingResult = goAsync()
        appScope.launch {
            try {
                val contest = repository.getCachedContestById(contestId) ?: return@launch
                scheduler.setContestReminder(contest, true)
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

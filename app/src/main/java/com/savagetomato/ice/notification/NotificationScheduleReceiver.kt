package com.savagetomato.ice.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.savagetomato.ice.di.ApplicationScope
import com.savagetomato.ice.widget.ContestWidgetSchedule
import com.savagetomato.ice.widget.WidgetUpdates
import com.savagetomato.ice.domain.util.runSuspendCatching
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NotificationScheduleReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ContestNotificationScheduler
    @Inject lateinit var delivery: ContestAlertDelivery
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        appScope.launch {
            try {
                runSuspendCatching {
                    if (intent.action == ContestWidgetSchedule.ACTION) {
                        WidgetUpdates.refreshNextContest(context)
                    } else if (intent.action == ACTION_CONTEST_ALARM) {
                        val segments = intent.data?.pathSegments.orEmpty()
                        val alert = ContestAlert.entries.firstOrNull { it.name == segments.firstOrNull() }
                        if (alert != null && segments.size == 2) {
                            delivery.deliver(
                                alert,
                                segments[1],
                                intent.getLongExtra(ContestNotificationScheduler.KEY_START_SECONDS, 0L),
                                intent.getLongExtra(ContestNotificationScheduler.KEY_LEAD_MINUTES, 0L)
                            )
                        }
                    } else {
                        runSuspendCatching { WidgetUpdates.refreshNextContest(context) }
                            .onFailure { Log.w("IceBackground", "Widget refresh failed", it) }
                        scheduler.rescheduleAll()
                    }
                }.onFailure { Log.w("IceNotifications", "Notification broadcast failed", it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_CONTEST_ALARM = "com.savagetomato.ice.CONTEST_ALARM"
    }
}

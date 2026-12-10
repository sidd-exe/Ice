package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.notification.IceNotificationManager
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.formatClockTime
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.resolveIs24Hour
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onReminderLeadTimeChange: (ReminderLeadTime) -> Unit,
    onLiveNotificationsChange: (Boolean) -> Unit,
    onLiveUpdatesChange: (Boolean) -> Unit,
    onEligible24hChange: (Boolean) -> Unit,
    onEligible30mChange: (Boolean) -> Unit,
    onDailyDigestChange: (Boolean) -> Unit,
    onDailyDigestTimeChange: (Int, Int) -> Unit,
    onContestStartedAlertChange: (Boolean) -> Unit,
    onAutoBellRegisteredContestsChange: (Boolean) -> Unit,
    onPracticeReminderEnabledChange: (Boolean) -> Unit,
    onPracticeReminderTimeChange: (Int, Int) -> Unit,
    onPracticeReminderDaysChange: (Set<Int>) -> Unit,
    onRescheduleNotifications: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val iceHaptics = LocalIceHaptics.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val timeFormatPref = LocalTimeFormatPreference.current
    val notifManager = remember(context) { IceNotificationManager(context) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var canPostPromoted by remember {
        mutableStateOf(notifManager.canPostPromotedNotifications())
    }

    DisposableEffect(lifecycleOwner, notifManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                canPostPromoted = notifManager.canPostPromotedNotifications()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onRescheduleNotifications()
        }
    }

    var showDigestTimeDialog by remember { mutableStateOf(false) }
    var showPracticeReminderTimeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomBarPadding + 20.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubScreenTopBar(title = "Notifications", onBack = onBack)

        AnimatedVisibility(visible = !hasNotificationPermission) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Notifications Disabled",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Grant permission so reminders, daily digests, and live countdowns can appear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            iceHaptics.click()
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Enable")
                    }
                }
            }
        }

        SettingsSectionHeader(title = "Contest Discovery")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "24-Hour Reminder",
                subtitle = "Alert 24 hours before eligible Codeforces or AtCoder contests",
                checked = uiState.eligible24hReminderEnabled,
                onCheckedChange = onEligible24hChange,
                shape = groupedCardShape(index = 0, count = 4)
            )

            SettingsToggleRow(
                title = "30-Minute Reminder",
                subtitle = "Urgent alert 30 minutes before eligible contests start",
                checked = uiState.eligible30mReminderEnabled,
                onCheckedChange = onEligible30mChange,
                shape = groupedCardShape(index = 1, count = 4)
            )

            SettingsToggleRow(
                title = "Daily Contest Digest",
                subtitle = "Morning summary of today's eligible contests",
                checked = uiState.dailyDigestEnabled,
                onCheckedChange = onDailyDigestChange,
                shape = groupedCardShape(index = 2, count = 4)
            )

            val formattedDigestTime = remember(
                uiState.dailyDigestHour,
                uiState.dailyDigestMinute,
                timeFormatPref
            ) {
                formatClockTime(
                    context = context,
                    hour24 = uiState.dailyDigestHour,
                    minute = uiState.dailyDigestMinute,
                    preference = timeFormatPref
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCardShape(index = 3, count = 4))
                    .clickable(enabled = uiState.dailyDigestEnabled) {
                        iceHaptics.click()
                        showDigestTimeDialog = true
                    },
                shape = groupedCardShape(index = 3, count = 4),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Daily Digest Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            }
                        )
                        Text(
                            text = "Tap to choose when the morning digest is sent",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.dailyDigestEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = formattedDigestTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Belled Contests & Live Countdown")

        val showPromotionPermissionRow = !canPostPromoted
        val belledGroupCount = if (showPromotionPermissionRow) 6 else 5
        var belledItemIdx = 0

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Auto-Bell Registered Contests",
                subtitle = "Automatically enable reminders when your Codeforces handle is registered",
                checked = uiState.autoBellRegisteredContests,
                onCheckedChange = onAutoBellRegisteredContestsChange,
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
            )

            SettingsToggleRow(
                title = "Live Contest Notification",
                subtitle = "Pinned live countdown bar before belled contests start",
                checked = uiState.liveNotificationsEnabled,
                onCheckedChange = onLiveNotificationsChange,
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
            )

            SettingsToggleRow(
                title = "Promoted Live Updates (Now Bar / Status Chip)",
                subtitle = "Show live contest countdown in the status bar chip & Samsung Now Bar (Android 16+)",
                checked = uiState.liveUpdatesEnabled,
                onCheckedChange = onLiveUpdatesChange,
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
            )

            if (showPromotionPermissionRow) {
                val promoShape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(promoShape)
                        .clickable {
                            iceHaptics.click()
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    shape = promoShape,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Allow Live Updates in System Settings",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Grant promoted notification access for status bar chips & Now Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                text = "Allow",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Live Countdown Lead Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "How early the live countdown starts before a belled contest",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ConnectedButtonGroup(
                        options = ReminderLeadTime.entries.map { lead ->
                            val shortLabel = when (lead) {
                                ReminderLeadTime.FIFTEEN_MIN -> "15m"
                                ReminderLeadTime.THIRTY_MIN -> "30m"
                                ReminderLeadTime.ONE_HOUR -> "1h"
                                ReminderLeadTime.THREE_HOURS -> "3h"
                            }
                            lead to shortLabel
                        },
                        selected = uiState.reminderLeadTime,
                        onSelect = onReminderLeadTimeChange
                    )
                }
            }

            SettingsToggleRow(
                title = "Contest Started Alert",
                subtitle = "High-priority notification when a belled contest begins",
                checked = uiState.contestStartedAlertEnabled,
                onCheckedChange = onContestStartedAlertChange,
                shape = groupedCardShape(index = belledItemIdx, count = belledGroupCount)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Practice Reminders")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Daily Practice Reminder",
                subtitle = "Nudge when today's daily Practice queue isn't finished yet",
                checked = uiState.practiceReminderEnabled,
                onCheckedChange = onPracticeReminderEnabledChange,
                shape = groupedCardShape(index = 0, count = 3)
            )

            val formattedPracticeTime = remember(
                uiState.practiceReminderHour,
                uiState.practiceReminderMinute,
                timeFormatPref
            ) {
                formatClockTime(
                    context = context,
                    hour24 = uiState.practiceReminderHour,
                    minute = uiState.practiceReminderMinute,
                    preference = timeFormatPref
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCardShape(index = 1, count = 3))
                    .clickable(enabled = uiState.practiceReminderEnabled) {
                        iceHaptics.click()
                        showPracticeReminderTimeDialog = true
                    },
                shape = groupedCardShape(index = 1, count = 3),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Reminder Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            }
                        )
                        Text(
                            text = "Smart-skips automatically if today's goal is already complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.practiceReminderEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = formattedPracticeTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 2, count = 3),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Active Days",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (uiState.practiceReminderEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                        dayLabels.forEach { (isoDay, label) ->
                            val selected = isoDay in uiState.practiceReminderDays
                            Surface(
                                onClick = {
                                    iceHaptics.tick()
                                    val next = if (selected && uiState.practiceReminderDays.size > 1) {
                                        uiState.practiceReminderDays - isoDay
                                    } else {
                                        uiState.practiceReminderDays + isoDay
                                    }
                                    onPracticeReminderDaysChange(next)
                                },
                                enabled = uiState.practiceReminderEnabled,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                color = when {
                                    !uiState.practiceReminderEnabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = when {
                                            !uiState.practiceReminderEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPracticeReminderTimeDialog) {
        val practiceTimePickerState = rememberTimePickerState(
            initialHour = uiState.practiceReminderHour.coerceIn(0, 23),
            initialMinute = uiState.practiceReminderMinute.coerceIn(0, 59),
            is24Hour = resolveIs24Hour(context, timeFormatPref)
        )
        AlertDialog(
            onDismissRequest = { showPracticeReminderTimeDialog = false },
            title = { Text("Practice Reminder Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = practiceTimePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPracticeReminderTimeDialog = false
                        onPracticeReminderTimeChange(practiceTimePickerState.hour, practiceTimePickerState.minute)
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPracticeReminderTimeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDigestTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = uiState.dailyDigestHour.coerceIn(0, 23),
            initialMinute = uiState.dailyDigestMinute.coerceIn(0, 59),
            is24Hour = resolveIs24Hour(context, timeFormatPref)
        )
        AlertDialog(
            onDismissRequest = { showDigestTimeDialog = false },
            title = { Text("Daily Digest Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDigestTimeDialog = false
                        onDailyDigestTimeChange(timePickerState.hour, timePickerState.minute)
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDigestTimeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

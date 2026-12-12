package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.notification.LiveContestService
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.formatDetailedSyncTimestamp
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun DataSyncSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onSyncModeChange: (SyncMode) -> Unit,
    onAutoSyncFrequencyChange: (AutoSyncFrequency) -> Unit,
    onSyncWifiOnlyChange: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSyncNow: () -> Unit,
    onClearCache: () -> Unit
) {
    val context = LocalContext.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val timeFormatPref = LocalTimeFormatPreference.current

    var showClearCacheDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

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
        SubScreenTopBar(title = "Data & Sync", onBack = onBack)

        SettingsSectionHeader(title = "Sync")

        val syncGroupCount = if (uiState.syncMode == SyncMode.AUTO) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = syncGroupCount),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sync Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ConnectedButtonGroup(
                        options = SyncMode.entries.map { it to it.label },
                        selected = uiState.syncMode,
                        onSelect = onSyncModeChange
                    )
                }
            }

            if (uiState.syncMode == SyncMode.AUTO) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedCardShape(index = 1, count = syncGroupCount),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Auto-Sync Frequency",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ConnectedButtonGroup(
                            options = AutoSyncFrequency.entries.map { it to it.label },
                            selected = uiState.autoSyncFrequency,
                            onSelect = onAutoSyncFrequencyChange,
                            showCheckIcon = false
                        )
                    }
                }
            }

            SettingsToggleRow(
                title = "Sync on Wi-Fi Only",
                subtitle = "Run scheduled background sync only on unmetered Wi-Fi",
                checked = uiState.syncWifiOnly,
                onCheckedChange = onSyncWifiOnlyChange,
                shape = groupedCardShape(index = syncGroupCount - 1, count = syncGroupCount)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Backup & Restore")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.UploadFile,
                title = "Export Settings (JSON)",
                subtitle = "Save handles, theme, category order & alerts",
                shape = groupedCardShape(index = 0, count = 2),
                onClick = { exportLauncher.launch("ice-settings-backup.json") }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Download,
                title = "Import Settings (JSON)",
                subtitle = "Restore preferences from a JSON backup file",
                shape = groupedCardShape(index = 1, count = 2),
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Storage")

        val lastSyncedLabel = remember(uiState.lastSyncedMillis, timeFormatPref) {
            formatDetailedSyncTimestamp(context, uiState.lastSyncedMillis, timeFormatPref)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 2),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Sync Now",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lastSyncedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onSyncNow,
                        enabled = !uiState.isSyncing && !uiState.isSavingHandles,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Syncing")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }

            SettingsNavRow(
                icon = Icons.Outlined.DeleteOutline,
                title = "Clear Local Cache",
                subtitle = "Remove cached contests, problems & stats",
                shape = groupedCardShape(index = 1, count = 2),
                onClick = {
                    if (!uiState.isSyncing && !uiState.isSavingHandles) {
                        showClearCacheDialog = true
                    }
                }
            )
        }
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear Local Cache?") },
            text = {
                Text(
                    "This removes locally cached profiles, submissions, problem catalogs, and contest schedules. Your handles and preferences are kept."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                    }
                ) {
                    Text("Clear Cache")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
internal fun DebugSubScreen(
    liveUpdatesEnabled: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    var isTestNotificationActive by rememberSaveable { mutableStateOf(false) }
    var totalSeconds by rememberSaveable { mutableIntStateOf(120) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(30) }

    fun showDebugSnackbar(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    fun formatMmSs(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun launchTestLiveNotification() {
        val safeTotal = totalSeconds.coerceAtLeast(10)
        val safeElapsed = elapsedSeconds.coerceIn(0, safeTotal - 5)
        val nowMillis = System.currentTimeMillis()
        val remainingSec = (safeTotal - safeElapsed).toLong()
        val startMillis = nowMillis + (remainingSec * 1000L)
        val alertStartMillis = nowMillis - (safeElapsed * 1000L)

        val intent = Intent(context, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_START
            putExtra(LiveContestService.EXTRA_CONTEST_ID, DEBUG_TEST_CONTEST_ID)
            putExtra(LiveContestService.EXTRA_CONTEST_NAME, "Ice Test Round (Simulated)")
            putExtra(LiveContestService.EXTRA_PLATFORM_NAME, "Codeforces")
            putExtra(LiveContestService.EXTRA_START_TIME_SECONDS, startMillis / 1000L)
            putExtra(LiveContestService.EXTRA_START_TIME_MILLIS, startMillis)
            putExtra(LiveContestService.EXTRA_ALERT_START_MILLIS, alertStartMillis)
            putExtra(LiveContestService.EXTRA_REGISTER_URL, "https://codeforces.com/contests")
            putExtra(LiveContestService.EXTRA_CONTEST_PAGE_URL, "https://codeforces.com/contests")
            putExtra(LiveContestService.EXTRA_IS_DEBUG_TEST, true)
            putExtra(LiveContestService.EXTRA_LIVE_UPDATES_ENABLED, liveUpdatesEnabled)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onSuccess {
            isTestNotificationActive = true
            showDebugSnackbar("Live notification started (${formatMmSs(safeElapsed)} / ${formatMmSs(safeTotal)}).")
        }.onFailure { err ->
            showDebugSnackbar(err.message ?: "Failed to start live test notification.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchTestLiveNotification()
        } else {
            showDebugSnackbar("Notification permission denied.")
        }
    }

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
        SubScreenTopBar(title = "Debug", onBack = onBack)

        SettingsSectionHeader(title = "Live Contest Notification")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 3),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Time",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatMmSs(totalSeconds)} (${totalSeconds}s)",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        state = remember { SliderState(totalSeconds.toFloat(), 0, 15f..600f) }.apply {
                            value = totalSeconds.toFloat()
                        },
                        onValueChange = { raw ->
                            val nextTotal = raw.roundToInt().coerceIn(15, 600)
                            totalSeconds = nextTotal
                            if (elapsedSeconds >= nextTotal - 5) {
                                elapsedSeconds = (nextTotal - 5).coerceAtLeast(0)
                            }
                        },
                    )

                    val maxElapsed = (totalSeconds - 5).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time Passed (Initial Elapsed)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatMmSs(elapsedSeconds)} (${elapsedSeconds}s)",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        state = remember(maxElapsed) {
                            SliderState(elapsedSeconds.toFloat(), 0, 0f..maxElapsed.toFloat())
                        }.apply {
                            value = elapsedSeconds.coerceIn(0, maxElapsed).toFloat()
                        },
                        onValueChange = { raw ->
                            elapsedSeconds = raw.roundToInt().coerceIn(0, maxElapsed)
                        },
                    )
                }
            }

            SettingsNavRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Start Test Live Notification",
                subtitle = "Launch at ${formatMmSs(elapsedSeconds)} / ${formatMmSs(totalSeconds)} progress",
                shape = groupedCardShape(index = 1, count = 3),
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        launchTestLiveNotification()
                    } else {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            SettingsNavRow(
                icon = Icons.Outlined.NotificationsOff,
                title = "Cancel Active Test Notification",
                subtitle = if (isTestNotificationActive) "Stop the running test countdown" else "No active test notification tracked",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = {
                    val cancelIntent = Intent(context, LiveContestService::class.java).apply {
                        action = LiveContestService.ACTION_CANCEL
                        putExtra(LiveContestService.EXTRA_CONTEST_ID, DEBUG_TEST_CONTEST_ID)
                    }
                    runCatching { context.startService(cancelIntent) }.getOrNull()
                    isTestNotificationActive = false
                    showDebugSnackbar("Test notification cancelled.")
                }
            )
        }
    }
}

private const val DEBUG_TEST_CONTEST_ID = "debug_test_contest"

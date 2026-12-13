package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.domain.model.AppLinks
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.ui.components.*
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import com.savagetomato.ice.update.*

@Composable
internal fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = LocalBottomBarPadding.current + 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubScreenTopBar(title, onBack)
        content()
    }
}

@Composable
internal fun PrimaryAction(label: String, icon: ImageVector, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalIceHaptics.current
    Button(
        onClick = { haptics.click(); action() }, interactionSource = source,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).expressivePress(source)
    ) {
        Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun SheetContent(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StatusEmblem(
    icon: ImageVector, busy: Boolean = false, percent: Int? = null,
    problem: Boolean = false, diagnostic: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalIceMotionConfig.current
    val fill = when {
        problem -> colors.errorContainer
        diagnostic -> colors.tertiaryContainer
        else -> colors.primaryContainer
    }
    val ink = when {
        problem -> colors.onErrorContainer
        diagnostic -> colors.onTertiaryContainer
        else -> colors.onPrimaryContainer
    }
    val morph = remember(diagnostic) {
        val flower = if (diagnostic) MaterialShapes.Clover4Leaf else MaterialShapes.Cookie9Sided
        Morph(MaterialShapes.Circle.normalized(), flower.normalized())
    }
    val path = remember { android.graphics.Path() }
    val matrix = remember { android.graphics.Matrix() }
    val bounds = remember { android.graphics.RectF() }
    val shape by animateFloatAsState(if (busy || percent != null) 0f else 1f,
        IceMotion.defaultSpatial(motion), label = "statusFlower")
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawPath(buildCenteredPath(morph, shape.coerceIn(0f, 1f), size.minDimension * .92f,
                center.x, center.y, path, matrix, bounds), fill)
        }
        when {
            busy && !motion.isReducedMotion -> LoadingIndicator(modifier = Modifier.size(52.dp), color = ink)
            percent != null && percent in 0..99 -> {
                CircularProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxSize(),
                    strokeWidth = 5.dp)
                Text("$percent%", style = MaterialTheme.typography.titleMedium, color = ink)
            }
            else -> Icon(icon, null, Modifier.size(44.dp), tint = ink)
        }
    }
}

@Composable
internal fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center)
}

@Composable
private fun UpdateStatus(vm: AppUpdatesViewModel, inSheet: Boolean) {
    val context = LocalContext.current
    val candidate = vm.snapshot?.update
    val percent = vm.progress
    val busy = vm.checking || vm.installing || percent == 100
    val (title, icon) = when {
        BuildConfig.DEBUG -> "Ice Dev" to Icons.Outlined.Code
        vm.checking -> "Checking for updates…" to Icons.Outlined.Refresh
        vm.installing || percent == 100 -> "Verifying update…" to Icons.Outlined.VerifiedUser
        percent == -1 && vm.retrying -> "Waiting to retry" to Icons.Outlined.Schedule
        percent == -1 -> "Download queued" to Icons.Outlined.Schedule
        percent != null -> "Downloading update" to Icons.Outlined.Download
        vm.ready -> "Ready to install" to Icons.Outlined.Verified
        vm.error != null -> "Update interrupted" to Icons.Outlined.ErrorOutline
        candidate != null -> "An update is here" to Icons.Outlined.Download
        vm.snapshot != null -> "You’re up to date" to Icons.Outlined.Done
        else -> "App updates" to Icons.Outlined.SystemUpdate
    }
    StatusEmblem(icon, busy, percent, problem = vm.error != null && !vm.ready)
    Text(title, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    if (candidate != null) {
        Text("${BuildConfig.VERSION_NAME}  →  ${candidate.version}", textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium)
        val type = if (candidate.prerelease) Channel.PRERELEASE else Channel.RELEASE
        val total = Formatter.formatShortFileSize(context, candidate.asset.size)
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Text("${type.label}  ·  $total  ·  ${candidate.date}", Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
        when {
            percent == -1 -> Caption(if (vm.preferences.wifiOnly) "Waiting for Wi-Fi and Android’s download scheduler."
                else "Waiting for a connection and Android’s download scheduler.")
            percent != null && percent < 100 -> {
                Caption("${Formatter.formatShortFileSize(context, vm.transferred)} of $total")
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
            vm.ready -> Caption("APK and signing certificate verified. Android will ask you to confirm.")
        }
    } else {
        Caption("Ice ${BuildConfig.VERSION_NAME}  ·  Build ${BuildConfig.VERSION_CODE}")
        if (BuildConfig.DEBUG) Caption("Local builds are updated from Android Studio.")
    }
    vm.error?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center)
    }
    if (inSheet && candidate != null && percent == null && !busy) ReleaseNotes(candidate)
    when {
        BuildConfig.DEBUG || vm.checking || vm.installing -> Unit
        percent != null -> {
            Caption("You can keep using Ice while the download runs.")
            OutlinedButton(onClick = vm::cancel) { Text("Cancel download") }
        }
        vm.ready -> PrimaryAction("Install update", Icons.Outlined.SystemUpdate) {
            vm.install { context.startActivity(it) }
        }
        candidate == null -> PrimaryAction(if (vm.error == null) "Check for updates" else "Try again",
            Icons.Outlined.Refresh) { vm.check() }
        !inSheet -> PrimaryAction("Review update", Icons.Outlined.Description) { vm.prompt = true }
        else -> PrimaryAction(if (vm.error == null) "Download update" else "Retry download",
            Icons.Outlined.Download) { vm.download() }
    }
    if (candidate != null && !busy && percent == null) {
        if (!inSheet && vm.ready) TextButton(onClick = { vm.prompt = true }) { Text("What’s new") }
        if (!inSheet || vm.error != null) TextButton(onClick = { vm.check() }) { Text("Check again") }
    }
    if (!inSheet) vm.snapshot?.let {
        Caption("Last checked ${DateUtils.getRelativeTimeSpanString(it.checked, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppUpdatesSubScreen(onBack: () -> Unit) {
    val vm = LocalUpdates.current
    val prefs = vm.preferences
    val context = LocalContext.current
    val mode = LocalLinkOpenMode.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    SettingsPage("App updates", onBack) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                UpdateStatus(vm, inSheet = false)
            }
        }
        SettingsSectionHeader("Update preferences")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(Icons.Outlined.Tune, "Release channel", prefs.selectedChannel().label,
                groupedCardShape(0, 4), { choosing = true })
            SettingsToggleRow("Check on startup", "Check GitHub at most once every six hours",
                prefs.checkOnStartup, { vm.change { p -> p.copy(checkOnStartup = it) } }, groupedCardShape(1, 4),
                icon = Icons.Outlined.Refresh)
            SettingsToggleRow("Download automatically", "Ask before installing",
                prefs.automaticDownload, { vm.change { p -> p.copy(automaticDownload = it) } }, groupedCardShape(2, 4),
                icon = Icons.Outlined.Download)
            SettingsToggleRow("Wi-Fi only", "Wait for Wi-Fi before downloading",
                prefs.wifiOnly, { vm.change { p -> p.copy(wifiOnly = it) } }, groupedCardShape(3, 4),
                icon = Icons.Outlined.Wifi)
        }
        if (!BuildConfig.DEBUG) UpdateNotificationAccess()
        SettingsSectionHeader("About updates")
        SettingsNavRow(Icons.Outlined.History, "Release history", "Browse previous releases on GitHub",
            groupedCardShape(0, 1), { openExternalUrl(context, "${AppLinks.GITHUB_REPO_URL}/releases", mode) })
    }
    if (choosing && !vm.prompt && vm.report == null) IceModalBottomSheet(onDismissRequest = { choosing = false }) {
        var selected by rememberSaveable { mutableStateOf(prefs.selectedChannel()) }
        SheetContent {
            Text("Release channel", style = MaterialTheme.typography.headlineSmall)
            Caption("Choose which updates you receive. Switching never downgrades Ice.")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Channel.entries.forEach { channel ->
                    ChannelOption(channel, channel == selected) { selected = channel }
                }
            }
            PrimaryAction("Done", Icons.Outlined.Check) {
                vm.change { it.copy(channel = selected.name) }
                choosing = false
            }
        }
    }
}

@Composable
private fun ChannelOption(channel: Channel, selected: Boolean, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalIceHaptics.current
    val source = remember { MutableInteractionSource() }
    val background by animateColorAsState(if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        IceMotion.fastEffects(LocalIceMotionConfig.current), label = "channelTone")
    Surface(shape = MaterialTheme.shapes.extraLarge, color = background,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        modifier = Modifier.fillMaxWidth().expressivePress(source)) {
        Row(Modifier.selectable(selected, interactionSource = source, indication = ripple(), role = Role.RadioButton) {
            haptics.tick()
            choose()
        }.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (channel == Channel.RELEASE) Icons.Outlined.Verified else Icons.Outlined.Science, null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(channel.label, style = MaterialTheme.typography.titleMedium)
                Text(channel.description, style = MaterialTheme.typography.bodyMedium)
            }
            RadioButton(selected, onClick = null)
        }
    }
}

@Composable
private fun UpdateNotificationAccess() {
    val context = LocalContext.current
    val notifications = remember(context) { UpdateNotifications(context) }
    var enabled by remember { mutableStateOf(notifications.enabled()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        enabled = notifications.enabled()
        onPauseOrDispose {}
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        enabled = notifications.enabled()
    }
    if (!enabled) SettingsNavRow(Icons.Outlined.NotificationsOff, "Update notifications are off",
        "Enable progress and ready-to-install alerts. Downloads still work here.", groupedCardShape(0, 1), {
            if (!requested && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requested = true
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }
        })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartupSheets(mode: LinkOpenMode) {
    val vm = LocalUpdates.current
    val report = vm.report
    if (report != null) {
        IceModalBottomSheet(onDismissRequest = { vm.report = null }) {
            CrashReportSheet(report, mode)
        }
    } else if (vm.prompt && !BuildConfig.DEBUG) {
        CompositionLocalProvider(LocalLinkOpenMode provides mode) {
            IceModalBottomSheet(onDismissRequest = { vm.prompt = false }) {
                SheetContent {
                    UpdateStatus(vm, inSheet = true)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = { vm.prompt = false }) {
                            Text(if (vm.progress == null) "Later" else "Continue in app")
                        }
                        if (vm.snapshot?.update != null && vm.progress == null && !vm.installing) {
                            TextButton(onClick = vm::skip) { Text("Skip version") }
                        }
                    }
                }
            }
        }
    }
}

package com.savagetomato.ice.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.domain.model.AppLinks
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.ui.components.*
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.expressivePress
import com.savagetomato.ice.update.*
import java.text.DateFormat
import java.util.Date

@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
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
private fun PrimaryAction(label: String, enabled: Boolean = true, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalIceHaptics.current
    Button(
        onClick = { haptics.click(); action() }, enabled = enabled, interactionSource = source,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).expressivePress(source, enabled)
    ) { Text(label) }
}

@Composable
private fun SheetContent(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
private fun ReleaseDetails(update: Update) {
    Text(update.version, style = MaterialTheme.typography.titleMedium)
    Text("${update.date}  ·  %.1f MB".format(update.asset.size / 1_000_000.0),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    if (update.notes.isNotBlank()) {
        var expanded by rememberSaveable(update.hash) { mutableStateOf(false) }
        var overflow by remember(update.hash) { mutableStateOf(false) }
        Text(update.notes.replace("### ", "").trim(), maxLines = if (expanded) Int.MAX_VALUE else 5,
            onTextLayout = { overflow = it.hasVisualOverflow }, style = MaterialTheme.typography.bodyMedium)
        if (expanded || overflow) {
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Show less" else "Show more") }
        }
    }
}

@Composable
private fun UpdateStatus(vm: AppUpdatesViewModel) {
    val context = LocalContext.current
    val update = vm.snapshot?.update
    val percent = vm.progress
    val title = when {
        vm.checking -> "Checking for updates…"
        vm.ready -> "Ready to install"
        update != null -> "Update available"
        vm.error != null -> "Update check failed"
        vm.snapshot != null -> "You’re up to date"
        else -> "Ice ${BuildConfig.VERSION_NAME}"
    }
    Text(title, style = MaterialTheme.typography.headlineSmall)
    if (update != null) ReleaseDetails(update)
    vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    when {
        vm.checking || vm.installing -> LinearProgressIndicator(Modifier.fillMaxWidth())
        percent != null -> {
            if (percent < 0) Text(if (vm.preferences.wifiOnly) "Queued · Wi-Fi only" else "Queued for download")
            else {
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                Text(if (percent == 100) "Verifying APK…" else "Downloading · $percent%")
            }
            OutlinedButton(onClick = vm::cancel) { Text("Cancel download") }
        }
        vm.ready -> PrimaryAction("Install update") { vm.install { context.startActivity(it) } }
        update != null -> PrimaryAction("Download update") { vm.download() }
        else -> PrimaryAction("Check for updates") { vm.check() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppUpdatesSubScreen(onBack: () -> Unit, onNightly: () -> Unit) {
    val vm = LocalUpdates.current
    val prefs = vm.preferences
    var choosing by rememberSaveable { mutableStateOf(false) }
    SettingsPage("App updates", onBack) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary)
                Text("Installed · ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelLarge)
                if (BuildConfig.DEBUG) Text("Local Ice Dev builds are updated from Android Studio.")
                else {
                    UpdateStatus(vm)
                    if (vm.snapshot?.update != null && vm.progress == null) {
                        TextButton(onClick = { vm.check() }, enabled = !vm.checking) { Text("Check again") }
                    }
                    vm.snapshot?.let {
                        Text("Last checked ${DateFormat.getDateTimeInstance().format(Date(it.checked))}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (!BuildConfig.DEBUG) {
            SettingsSectionHeader("Update preferences")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsToggleRow("Check on startup", "Check GitHub at most once every six hours",
                    prefs.checkOnStartup, { vm.change { p -> p.copy(checkOnStartup = it) } }, groupedCardShape(0, 4))
                if (!isNightly) SettingsNavRow(Icons.Outlined.Tune, "Release channel", prefs.selectedChannel().label,
                    groupedCardShape(1, 4), { choosing = true })
                SettingsToggleRow("Download automatically", "Android will ask before installing",
                    prefs.automaticDownload, { vm.change { p -> p.copy(automaticDownload = it) } }, groupedCardShape(2, 4))
                SettingsToggleRow("Wi-Fi only", "Use Wi-Fi for APK downloads",
                    prefs.wifiOnly, { vm.change { p -> p.copy(wifiOnly = it) } }, groupedCardShape(3, 4))
            }
        }
        if (isNightly) Text("Nightly builds are scheduled at 00:00 UTC when dev has new commits.")
        else {
            SettingsSectionHeader("Development")
            SettingsNavRow(Icons.Outlined.NightsStay, "Ice Nightly", "Try upcoming features alongside Ice",
                groupedCardShape(0, 1), onNightly)
        }
    }
    if (choosing) IceModalBottomSheet(onDismissRequest = { choosing = false }) {
        SheetContent {
            Text("Release channel", style = MaterialTheme.typography.headlineSmall)
            Text("Switching channels never downgrades Ice.")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Channel.entries.reversed().forEachIndexed { index, channel ->
                    val selected = prefs.selectedChannel() == channel
                    SettingsNavRow(Icons.Outlined.SystemUpdate, channel.label, channel.description,
                        groupedCardShape(index, Channel.entries.size), {
                            vm.change { it.copy(channel = channel.name) }
                            choosing = false
                        }, modifier = Modifier.semantics { this.selected = selected },
                        trailing = { RadioButton(selected, onClick = null) })
                }
            }
        }
    }
}

@Composable
internal fun NightlySubScreen(onBack: () -> Unit) {
    val vm = LocalUpdates.current
    val context = LocalContext.current
    val mode = LocalLinkOpenMode.current
    LaunchedEffect(vm) { vm.loadPreview() }
    SettingsPage("Ice Nightly", onBack) {
        Text("Try the latest changes from dev. Builds are scheduled at 00:00 UTC when new commits are available.")
        Text("Nightly installs alongside Ice with its own data and updates. Experimental features may be unstable.")
        val preview = vm.preview
        if (preview != null) {
            ReleaseDetails(preview)
            PrimaryAction("Download Ice Nightly") { openExternalUrl(context, preview.url, mode) }
        } else if (vm.previewError == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.previewError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = vm::loadPreview) { Text("Retry") }
        }
        SettingsNavRow(Icons.Outlined.Code, "View on GitHub", "Release notes and SHA-256 checksum",
            groupedCardShape(0, 1), { openExternalUrl(context, "${AppLinks.GITHUB_REPO_URL}/releases/tag/nightly", mode) })
    }
}

@Composable
internal fun DiagnosticsSubScreen(onBack: () -> Unit) {
    val vm = LocalUpdates.current
    val context = LocalContext.current
    val mode = LocalLinkOpenMode.current
    SettingsPage("Diagnostics", onBack) {
        SettingsToggleRow("Save crash reports locally", "Keep up to five reports for seven days. Nothing is sent automatically.",
            vm.preferences.saveCrashes, { vm.change { p -> p.copy(saveCrashes = it) } }, groupedCardShape(0, 1))
        SettingsSectionHeader("Previous crash reports")
        if (vm.reports.isEmpty()) Text("No saved reports")
        else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                vm.reports.forEachIndexed { i, item ->
                    SettingsNavRow(Icons.Outlined.BugReport, item.text.lineSequence().first().substringAfterLast('.'),
                        DateFormat.getDateTimeInstance().format(Date(item.time)), groupedCardShape(i, vm.reports.size),
                        { vm.report = item })
                }
            }
            TextButton(onClick = vm::clearReports) { Text("Clear crash reports") }
        }
        SettingsNavRow(Icons.Outlined.Code, "Report a bug", "Open an issue on GitHub", groupedCardShape(0, 1),
            { openExternalUrl(context, "${AppLinks.GITHUB_ISSUES_URL}/new/choose", mode) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartupSheets(mode: LinkOpenMode) {
    val vm = LocalUpdates.current
    val context = LocalContext.current
    val report = vm.report
    if (report != null) {
        IceModalBottomSheet(onDismissRequest = { vm.report = null }) {
            SheetContent {
                Text("Ice closed unexpectedly", style = MaterialTheme.typography.headlineSmall)
                Text("Review the report before opening a public GitHub issue. The full report will be copied for pasting if it’s too long.")
                Text(report.text, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()))
                fun copy() {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("Ice crash report", report.text))
                }
                PrimaryAction("Copy & report on GitHub") {
                    copy()
                    openExternalUrl(context, report.issueUrl(), mode)
                }
                TextButton(onClick = { copy() }) { Text("Copy report") }
                TextButton(onClick = { vm.report = null }) { Text("Dismiss") }
            }
        }
    } else if (vm.prompt) {
        IceModalBottomSheet(onDismissRequest = { vm.prompt = false }) {
            SheetContent {
                UpdateStatus(vm)
                TextButton(onClick = { vm.prompt = false }) { Text("Later") }
                TextButton(onClick = vm::skip) { Text("Skip this version") }
            }
        }
    }
}

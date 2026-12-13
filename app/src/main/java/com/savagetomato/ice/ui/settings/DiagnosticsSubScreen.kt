package com.savagetomato.ice.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.diagnostics.CrashReport
import com.savagetomato.ice.domain.model.AppLinks
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.ui.components.*
import java.text.DateFormat
import java.util.Date

private val CrashReport.summary get() = text.lineSequence().first().substringAfterLast('.')
private val CrashReport.timestamp get() = DateFormat.getDateTimeInstance().format(Date(time))

@Composable
internal fun DiagnosticsSubScreen(onBack: () -> Unit) {
    val vm = LocalUpdates.current
    val context = LocalContext.current
    val mode = LocalLinkOpenMode.current
    val count = vm.reports.size
    var clearing by rememberSaveable { mutableStateOf(false) }
    SettingsPage("Diagnostics", onBack) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusEmblem(Icons.Outlined.FavoriteBorder, diagnostic = true)
                Text(when (count) {
                    0 -> "No saved reports"
                    1 -> "1 saved report"
                    else -> "$count saved reports"
                }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Caption("Reports stay on this device. You choose what to share.")
            }
        }
        SettingsSectionHeader("Privacy")
        SettingsToggleRow("Save crash reports", "Keep up to five reports for seven days",
            vm.preferences.saveCrashes, { vm.change { p -> p.copy(saveCrashes = it) } }, groupedCardShape(0, 1),
            icon = Icons.Outlined.Lock)
        if (count > 0) {
            SettingsSectionHeader("Recent reports")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                vm.reports.forEachIndexed { i, item ->
                    SettingsNavRow(Icons.Outlined.BugReport, item.summary, item.timestamp, groupedCardShape(i, count),
                        { vm.report = item })
                }
            }
            TextButton(onClick = { clearing = true }) { Text("Clear crash reports") }
        }
        SettingsSectionHeader("Support")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(Icons.Outlined.BugReport, "Report a bug", "Describe a problem on GitHub", groupedCardShape(0, 3),
                { openExternalUrl(context, "${AppLinks.GITHUB_ISSUES_URL}/new?template=bug_report.yml", mode) })
            SettingsNavRow(Icons.Outlined.Lightbulb, "Request a feature", "Share an idea on GitHub", groupedCardShape(1, 3),
                { openExternalUrl(context, "${AppLinks.GITHUB_ISSUES_URL}/new?template=feature_request.yml", mode) })
            SettingsNavRow(Icons.Outlined.PrivacyTip, "Privacy policy", "How Ice handles your data", groupedCardShape(2, 3),
                { openExternalUrl(context, "${AppLinks.GITHUB_REPO_URL}/blob/main/PRIVACY.md", mode) })
        }
    }
    if (clearing) AlertDialog(onDismissRequest = { clearing = false }, title = { Text("Clear saved reports?") },
        text = { Text("This removes all crash reports from this device.") },
        confirmButton = { TextButton(onClick = { clearing = false; vm.clearReports() }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = { clearing = false }) { Text("Cancel") } })
}

@Composable
internal fun CrashReportSheet(report: CrashReport, mode: LinkOpenMode) {
    val vm = LocalUpdates.current
    val context = LocalContext.current
    var details by rememberSaveable(report.time) { mutableStateOf(false) }
    var copied by remember(report.time) { mutableStateOf(false) }
    fun copy() {
        context.getSystemService(ClipboardManager::class.java)?.let {
            it.setPrimaryClip(ClipData.newPlainText("Ice crash report", report.text))
            copied = true
        }
    }
    SheetContent {
        StatusEmblem(Icons.Outlined.FavoriteBorder, diagnostic = true)
        Text("Ice closed unexpectedly", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Caption("Your report can help us fix the problem. Nothing is sent automatically.")
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(report.summary, style = MaterialTheme.typography.titleMedium)
                Text(report.timestamp, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                report.text.lineSequence().drop(1).take(2).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = { details = !details }) {
                    Text(if (details) "Hide technical details" else "View technical details")
                    Icon(if (details) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                }
                if (details) SelectionContainer {
                    Text(report.text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()))
                }
            }
        }
        Caption("Reporting copies the full trace and opens a public GitHub issue draft. Review it before submitting.")
        PrimaryAction("Copy & report on GitHub", Icons.AutoMirrored.Outlined.OpenInNew) {
            copy()
            openExternalUrl(context, report.issueUrl(), mode)
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilledTonalButton(onClick = { copy() }) { Text(if (copied) "Copied" else "Copy report") }
            TextButton(onClick = { vm.report = null }) { Text("Dismiss") }
            TextButton(onClick = { vm.deleteReport(report) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        }
    }
}

package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.theme.expressivePress
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun DebugSubScreen(
    liveUpdatesEnabled: Boolean,
    onBack: () -> Unit,
    model: DebugViewModel = hiltViewModel()
) {
    val state by model.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalIceHaptics.current
    val runPress = remember { MutableInteractionSource() }
    val resetPress = remember { MutableInteractionSource() }
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    var duration by rememberSaveable { mutableIntStateOf(60) }
    var elapsed by rememberSaveable { mutableIntStateOf(0) }
    var pending by rememberSaveable { mutableStateOf<Scenario?>(null) }
    var details by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(model) {
        model.refreshHealth()
        onPauseOrDispose { }
    }

    fun submit(test: Scenario?) {
        model.run(test, duration, elapsed, liveUpdatesEnabled)
        if (test != null) {
            details = false
            scope.launch { scroll.scrollTo(0) }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.let(::submit)
        else scope.launch { snackbar.showSnackbar("Notification permission denied") }
        pending = null
        model.refreshHealth()
    }
    fun start(test: Scenario) {
        if (test.alerts && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pending = test
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else submit(test)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomBarPadding + 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubScreenTopBar(title = "Debug", onBack = onBack)
        SettingsNavRow(
            Icons.Outlined.Sync, "System health",
            state.healthSummary,
            groupedCardShape(0, 1), onClick = { model.refreshHealth(); details = !details }
        )
        if (details) {
            LabPanel {
                Text(state.health, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = {
                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}"))
                    runCatching { context.startActivity(intent) }.onFailure {
                        scope.launch { snackbar.showSnackbar("Alarm settings unavailable") }
                    }
                }) { Text("Alarm settings") }
            }
        }

        SettingsSectionHeader(title = "Contest Lab")
        LabPanel(highlight = true) {
            Text("Full simulation", style = MaterialTheme.typography.titleLarge)
            Text("Follow the alert and widget together. Round 2 starts 30 seconds after round 1.",
                style = MaterialTheme.typography.bodyMedium)
            ConnectedButtonGroup(
                options = listOf(30 to "30 sec", 60 to "1 min", 300 to "5 min"),
                selected = duration,
                onSelect = { duration = it; elapsed = 0 },
                showCheckIcon = false
            )
            Button(
                onClick = { haptics.click(); start(Scenario.FULL) },
                enabled = !state.busy,
                interactionSource = runPress,
                modifier = Modifier.fillMaxWidth().expressivePress(interactionSource = runPress)
            ) {
                Text("Run simulation")
            }
        }

        LabPanel {
            Text("Test activity", style = MaterialTheme.typography.titleMedium)
            state.run?.let { Timeline(it) }
            Text(if (state.busy) "Updating tests…" else state.status, style = MaterialTheme.typography.bodyMedium)
            FilledTonalButton(
                onClick = { haptics.click(); submit(null) },
                enabled = !state.busy,
                interactionSource = resetPress,
                modifier = Modifier.fillMaxWidth().expressivePress(interactionSource = resetPress)
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset all tests")
            }
        }

        SettingsSectionHeader(title = "Individual tests")
        Text("Each test replaces the previous run. Reset restores real contests and clears test alerts.",
            style = MaterialTheme.typography.bodyMedium)
        LabPanel {
            Text("Live preview · start at ${clock(elapsed)} of ${clock(duration)}",
                style = MaterialTheme.typography.titleSmall)
            Slider(
                state = remember(duration) {
                    SliderState(elapsed.toFloat(), 0, 0f..(duration - 1).toFloat())
                }.apply { value = elapsed.toFloat() },
                onValueChange = { elapsed = it.roundToInt() }
            )
        }
        val tests = Scenario.entries.filterNot { it == Scenario.FULL }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            tests.forEachIndexed { index, test ->
                SettingsNavRow(
                    if (test.rounds != null) Icons.Outlined.Widgets else Icons.Outlined.NotificationsActive,
                    test.title, test.description(duration), groupedCardShape(index, tests.size),
                    onClick = { start(test) }
                )
            }
        }
    }
}

@Composable
private fun LabPanel(highlight: Boolean = false, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (highlight) colors.primaryContainer else colors.surfaceContainer
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun Timeline(run: DebugRun) {
    val now by produceState(System.currentTimeMillis() / 1000, run) {
        do {
            value = System.currentTimeMillis() / 1000
            if (value >= run.end) break
            delay(1000 - System.currentTimeMillis() % 1000)
        } while (true)
    }
    Text(run.scenario.title + " · " + run.phase(now), style = MaterialTheme.typography.labelLarge)
    val remaining = run.secondsLeft(now)
    Text(clock(remaining) + "  ·  " + (run.progress(now) * 100).roundToInt() + "%", style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"))
    LinearProgressIndicator(progress = { run.progress(now) }, modifier = Modifier.fillMaxWidth())
}

private fun clock(seconds: Int) = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)

private fun Scenario.description(duration: Int) = when (this) {
    Scenario.LIVE -> "Preview the notification from the selected position"
    Scenario.BACKGROUND -> "Lock the phone · reminder in 1 min, start in 2 min"
    Scenario.START -> "Countdown now · start alert in 30 sec"
    Scenario.SINGLE -> "One round in ${clock(duration)}, then an empty widget"
    Scenario.ROLLOVER -> "First start in ${clock(duration)}, then another 30 sec later"
    Scenario.EMPTY -> "No contests for ${clock(duration)}"
    Scenario.FULL -> "Notification and widget"
}

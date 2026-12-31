package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.graphics.shapes.Morph
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.savagetomato.ice.domain.model.ContestPreview
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.buildCenteredPath
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DebugSubScreen(
    liveUpdatesEnabled: Boolean,
    debugToolsUnlocked: Boolean = false,
    onDebugToolsUnlockedChange: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    model: DebugViewModel = hiltViewModel()
) {
    val state by model.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalIceHaptics.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    var duration by rememberSaveable { mutableIntStateOf(60) }
    var elapsed by rememberSaveable { mutableIntStateOf(0) }
    var pending by rememberSaveable { mutableStateOf<Scenario?>(null) }
    var healthExpanded by rememberSaveable { mutableStateOf(false) }

    val clampedElapsed = elapsed.coerceIn(0, (duration - 1).coerceAtLeast(0))

    val now by produceState(System.currentTimeMillis() / 1000, state.run) {
        val activeRun = state.run
        value = System.currentTimeMillis() / 1000
        if (activeRun == null) return@produceState
        while (value < activeRun.end) {
            delay(1000 - System.currentTimeMillis() % 1000)
            value = System.currentTimeMillis() / 1000
        }
    }

    LifecycleResumeEffect(model) {
        model.refreshHealth()
        onPauseOrDispose { }
    }

    fun submit(test: Scenario?) {
        model.run(test, duration, clampedElapsed, liveUpdatesEnabled)
        if (test != null) {
            healthExpanded = false
            scope.launch { scroll.animateScrollTo(0) }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pending?.let(::submit)
        else scope.launch { snackbar.showSnackbar("Notification permission denied") }
        pending = null
        model.refreshHealth()
    }

    fun start(test: Scenario) {
        if (test.alerts && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pending = test
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            submit(test)
        }
    }

    fun openAlarmSettings() {
        val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbar.showSnackbar("Alarm settings unavailable") }
        }
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbar.showSnackbar("Notification settings unavailable") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomBarPadding + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SubScreenTopBar(
            title = "Contest Lab",
            onBack = onBack,
            actions = {
                LabPill(
                    label = "DEBUG",
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        )

        LabHeroCard(
            state = state,
            now = now,
            duration = duration,
            onDurationChange = { next ->
                duration = next
                elapsed = 0
            },
            onRunSimulation = {
                haptics.confirm()
                start(Scenario.FULL)
            },
            onReset = {
                haptics.click()
                submit(null)
            }
        )

        HealthAccordionCard(
            state = state,
            expanded = healthExpanded,
            onToggle = {
                haptics.click()
                model.refreshHealth()
                healthExpanded = !healthExpanded
            },
            onRefresh = {
                haptics.click()
                model.refreshHealth()
            },
            onOpenAlarmSettings = ::openAlarmSettings,
            onOpenNotificationSettings = ::openNotificationSettings
        )

        Spacer(modifier = Modifier.height(2.dp))
        SectionHeaderRow(
            title = "Notification lab",
            badgeLabel = if (liveUpdatesEnabled) "Live on" else "Live off",
            badgePositive = liveUpdatesEnabled
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LivePreviewCard(
                duration = duration,
                elapsed = clampedElapsed,
                isActive = state.run?.scenario == Scenario.LIVE && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(0, 3),
                onElapsedChange = { next ->
                    if (next != elapsed) {
                        elapsed = next
                    }
                },
                onRun = {
                    haptics.click()
                    start(Scenario.LIVE)
                }
            )
            ScenarioRow(
                icon = Icons.Outlined.Bedtime,
                title = Scenario.BACKGROUND.title,
                subtitle = "Lock the phone · reminder at 1m, start at 2m",
                badge = "2 min",
                isActive = state.run?.scenario == Scenario.BACKGROUND && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(1, 3),
                onClick = { start(Scenario.BACKGROUND) }
            )
            ScenarioRow(
                icon = Icons.Outlined.AlarmOn,
                title = Scenario.START.title,
                subtitle = "Countdown now · start alert in 30 sec",
                badge = "30 sec",
                isActive = state.run?.scenario == Scenario.START && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(2, 3),
                onClick = { start(Scenario.START) }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        SectionHeaderRow(
            title = "Widget lab",
            badgeLabel = if (state.hasContestWidget) "Widget ready" else "No widget",
            badgePositive = state.hasContestWidget
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ScenarioRow(
                icon = Icons.Outlined.Timer,
                title = Scenario.SINGLE.title,
                subtitle = "One round in ${clock(duration)}, then an empty widget",
                badge = shortDuration(duration),
                isActive = state.run?.scenario == Scenario.SINGLE && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(0, 3),
                onClick = { start(Scenario.SINGLE) }
            )
            ScenarioRow(
                icon = Icons.Outlined.SyncAlt,
                title = Scenario.ROLLOVER.title,
                subtitle = "First start in ${clock(duration)}, then another 30s later",
                badge = "${shortDuration(duration)} +30s",
                isActive = state.run?.scenario == Scenario.ROLLOVER && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(1, 3),
                onClick = { start(Scenario.ROLLOVER) }
            )
            ScenarioRow(
                icon = Icons.Outlined.Widgets,
                title = Scenario.EMPTY.title,
                subtitle = "Show no upcoming contests for ${clock(duration)}",
                badge = shortDuration(duration),
                isActive = state.run?.scenario == Scenario.EMPTY && now < (state.run?.end ?: 0L),
                enabled = !state.busy,
                shape = groupedCardShape(2, 3),
                onClick = { start(Scenario.EMPTY) }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        SettingsSectionHeader(title = "Visibility")

        SettingsToggleRow(
            title = "Show in About ice",
            subtitle = "Keep quick access below Version. Turn off to require 7 taps again.",
            checked = debugToolsUnlocked,
            onCheckedChange = { enabled ->
                onDebugToolsUnlockedChange(enabled)
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(
                        if (enabled) "Developer tools shown in About ice"
                        else "Hidden from About ice · tap Version 7 times to unlock"
                    )
                }
            },
            shape = groupedCardShape(0, 1),
            icon = Icons.Outlined.VisibilityOff
        )

        Text(
            text = "Each test replaces the previous run. Reset clears simulated alerts and restores real contest data.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

private enum class HeroVisualState { IDLE, RUNNING, ENDED, ERROR }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LabHeroCard(
    state: DebugState,
    now: Long,
    duration: Int,
    onDurationChange: (Int) -> Unit,
    onRunSimulation: () -> Unit,
    onReset: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalIceMotionConfig.current
    val run = state.run
    val isEnded = run != null && now >= run.end
    val isRunning = run != null && now < run.end

    val visualState = when {
        state.isError -> HeroVisualState.ERROR
        isRunning -> HeroVisualState.RUNNING
        isEnded -> HeroVisualState.ENDED
        else -> HeroVisualState.IDLE
    }

    val containerColor by animateColorAsState(
        targetValue = when (visualState) {
            HeroVisualState.ERROR -> colors.errorContainer
            HeroVisualState.RUNNING -> colors.primaryContainer
            HeroVisualState.ENDED -> colors.secondaryContainer
            HeroVisualState.IDLE -> colors.surfaceContainer
        },
        animationSpec = IceMotion.defaultEffects(motion),
        label = "labHeroBg"
    )
    val contentColor by animateColorAsState(
        targetValue = when (visualState) {
            HeroVisualState.ERROR -> colors.onErrorContainer
            HeroVisualState.RUNNING -> colors.onPrimaryContainer
            HeroVisualState.ENDED -> colors.onSecondaryContainer
            HeroVisualState.IDLE -> colors.onSurface
        },
        animationSpec = IceMotion.defaultEffects(motion),
        label = "labHeroFg"
    )
    val mutedColor = when (visualState) {
        HeroVisualState.IDLE -> colors.onSurfaceVariant
        else -> contentColor.copy(alpha = 0.82f)
    }
    val emblemFill = when (visualState) {
        HeroVisualState.ERROR -> colors.error.copy(alpha = 0.16f)
        HeroVisualState.RUNNING -> colors.primary.copy(alpha = 0.16f)
        HeroVisualState.ENDED -> colors.secondary.copy(alpha = 0.16f)
        HeroVisualState.IDLE -> colors.primaryContainer
    }
    val emblemInk = when (visualState) {
        HeroVisualState.ERROR -> colors.onErrorContainer
        HeroVisualState.RUNNING -> colors.primary
        HeroVisualState.ENDED -> colors.onSecondaryContainer
        HeroVisualState.IDLE -> colors.onPrimaryContainer
    }
    val badgeBg = when (visualState) {
        HeroVisualState.ERROR -> colors.error
        HeroVisualState.RUNNING -> colors.primary
        HeroVisualState.ENDED -> colors.secondary
        HeroVisualState.IDLE -> colors.secondaryContainer
    }
    val badgeFg = when (visualState) {
        HeroVisualState.ERROR -> colors.onError
        HeroVisualState.RUNNING -> colors.onPrimary
        HeroVisualState.ENDED -> colors.onSecondary
        HeroVisualState.IDLE -> colors.onSecondaryContainer
    }
    val segmentSelectedBg = when (visualState) {
        HeroVisualState.ERROR -> colors.error
        HeroVisualState.RUNNING -> colors.primary
        HeroVisualState.ENDED -> colors.secondary
        HeroVisualState.IDLE -> colors.primaryContainer
    }
    val segmentSelectedFg = when (visualState) {
        HeroVisualState.ERROR -> colors.onError
        HeroVisualState.RUNNING -> colors.onPrimary
        HeroVisualState.ENDED -> colors.onSecondary
        HeroVisualState.IDLE -> colors.onPrimaryContainer
    }
    val segmentUnselectedBg = when (visualState) {
        HeroVisualState.ERROR -> colors.onErrorContainer.copy(alpha = 0.12f).compositeOver(colors.errorContainer)
        HeroVisualState.RUNNING -> colors.onPrimaryContainer.copy(alpha = 0.12f).compositeOver(colors.primaryContainer)
        HeroVisualState.ENDED -> colors.onSecondaryContainer.copy(alpha = 0.12f).compositeOver(colors.secondaryContainer)
        HeroVisualState.IDLE -> colors.surfaceContainerHigh
    }
    val segmentUnselectedFg = when (visualState) {
        HeroVisualState.IDLE -> colors.onSurfaceVariant
        else -> contentColor
    }
    val subtleChipBg = when (visualState) {
        HeroVisualState.ERROR -> colors.onErrorContainer.copy(alpha = 0.14f).compositeOver(colors.errorContainer)
        HeroVisualState.RUNNING -> colors.onPrimaryContainer.copy(alpha = 0.14f).compositeOver(colors.primaryContainer)
        HeroVisualState.ENDED -> colors.onSecondaryContainer.copy(alpha = 0.14f).compositeOver(colors.secondaryContainer)
        HeroVisualState.IDLE -> colors.surfaceContainerHigh
    }
    val subtleChipFg = when (visualState) {
        HeroVisualState.IDLE -> colors.onSurface
        else -> contentColor
    }

    val runPress = remember { MutableInteractionSource() }
    val resetPress = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Emblem + Title + Live status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LabEmblem(
                    visualState = visualState,
                    busy = state.busy,
                    fill = emblemFill,
                    ink = emblemInk
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badgeText = when {
                        state.busy -> "UPDATING"
                        visualState == HeroVisualState.ERROR -> "NEEDS ATTENTION"
                        visualState == HeroVisualState.RUNNING -> "LIVE"
                        visualState == HeroVisualState.ENDED -> "COMPLETE"
                        else -> "READY"
                    }
                    LabPill(
                        label = badgeText,
                        container = badgeBg,
                        content = badgeFg,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Text(
                        text = run?.scenario?.title ?: "Full simulation",
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor
                    )
                    Text(
                        text = when {
                            state.busy -> "Applying test schedule…"
                            state.isError -> state.status
                            isRunning -> run.phase(now)
                            isEnded -> "Test window ended · tap Reset to restore"
                            else -> "Alert + widget preview together. Round 2 starts 30s after round 1."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor
                    )
                }
            }

            // Live Countdown Telemetry when a run is present
            AnimatedVisibility(
                visible = run != null,
                enter = expandVertically(IceMotion.defaultEffects(motion)) + fadeIn(IceMotion.defaultEffects(motion)),
                exit = shrinkVertically(IceMotion.fastEffects(motion)) + fadeOut(IceMotion.fastEffects(motion))
            ) {
                if (run != null) {
                    val remaining = run.secondsLeft(now)
                    val progress = run.progress(now)
                    val percent = (progress * 100).roundToInt().coerceIn(0, 100)
                    val accent = when (visualState) {
                        HeroVisualState.ERROR -> colors.error
                        HeroVisualState.ENDED -> colors.secondary
                        else -> colors.primary
                    }
                    val track = accent.copy(alpha = 0.2f)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isEnded) "Timeline finished" else "Next boundary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor
                                )
                                Text(
                                    text = clock(remaining),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = contentColor
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = subtleChipBg
                            ) {
                                Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = subtleChipFg,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (isRunning && !motion.isReducedMotion) {
                            LinearWavyProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = accent,
                                trackColor = track
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = accent,
                                trackColor = track
                            )
                        }

                        PhaseMilestoneTrack(
                            run = run,
                            now = now,
                            activeColor = accent,
                            inactiveColor = track,
                            textColor = mutedColor,
                            activeTextColor = contentColor
                        )
                    }
                }
            }

            // Window Length Control
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Window length",
                        style = MaterialTheme.typography.labelLarge,
                        color = mutedColor
                    )
                    Text(
                        text = clock(duration),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = contentColor
                    )
                }
                ConnectedButtonGroup(
                    options = listOf(30 to "30 sec", 60 to "1 min", 300 to "5 min"),
                    selected = duration,
                    onSelect = onDurationChange,
                    showCheckIcon = false,
                    selectedContainerColor = segmentSelectedBg,
                    selectedContentColor = segmentSelectedFg,
                    unselectedContainerColor = segmentUnselectedBg,
                    unselectedContentColor = segmentUnselectedFg
                )
            }

            // Actions (FlowRow gracefully wraps under large font scales)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRunSimulation,
                    enabled = !state.busy,
                    interactionSource = runPress,
                    shape = CircleShape,
                    colors = if (visualState == HeroVisualState.ERROR) {
                        ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1.35f, fill = true)
                        .heightIn(min = 52.dp)
                        .expressivePress(interactionSource = runPress)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isRunning) "Restart" else "Run simulation",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onReset,
                    enabled = !state.busy,
                    interactionSource = resetPress,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = subtleChipBg,
                        contentColor = subtleChipFg
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .expressivePress(interactionSource = resetPress)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reset",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LabEmblem(
    visualState: HeroVisualState,
    busy: Boolean,
    fill: Color,
    ink: Color
) {
    val motion = LocalIceMotionConfig.current
    val morph = remember(visualState) {
        val target = when (visualState) {
            HeroVisualState.ERROR -> MaterialShapes.Clover4Leaf
            HeroVisualState.RUNNING -> MaterialShapes.SoftBurst
            HeroVisualState.ENDED -> MaterialShapes.Cookie9Sided
            HeroVisualState.IDLE -> MaterialShapes.Cookie9Sided
        }
        Morph(MaterialShapes.Circle.normalized(), target.normalized())
    }
    val shapeProgress by animateFloatAsState(
        targetValue = if (busy) 0f else 1f,
        animationSpec = IceMotion.defaultSpatial(motion),
        label = "labEmblemMorph"
    )
    val shouldSpin = visualState == HeroVisualState.RUNNING && !busy && !motion.isReducedMotion
    val spinTransition = rememberInfiniteTransition(label = "labEmblemSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "labEmblemAngle"
    )
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val bounds = remember { RectF() }

    val icon = when (visualState) {
        HeroVisualState.ERROR -> Icons.Outlined.ErrorOutline
        HeroVisualState.RUNNING -> Icons.Outlined.Timer
        HeroVisualState.ENDED -> Icons.Outlined.TaskAlt
        HeroVisualState.IDLE -> Icons.Outlined.Science
    }

    Box(
        modifier = Modifier.size(74.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = buildCenteredPath(
                morph = morph,
                progress = shapeProgress.coerceIn(0f, 1f),
                shapeSize = size.minDimension * 0.96f,
                centerX = center.x,
                centerY = center.y,
                androidPath = androidPath,
                matrix = matrix,
                rectF = bounds
            )
            rotate(degrees = if (shouldSpin) spinAngle else 0f, pivot = center) {
                drawPath(path = path, color = fill)
            }
        }
        if (busy && !motion.isReducedMotion) {
            LoadingIndicator(
                modifier = Modifier.size(38.dp),
                color = ink
            )
        } else {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    fadeIn(IceMotion.fastEffects(motion)) togetherWith fadeOut(IceMotion.fastEffects(motion))
                },
                label = "labEmblemIcon"
            ) { targetIcon ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
private fun PhaseMilestoneTrack(
    run: DebugRun,
    now: Long,
    activeColor: Color,
    inactiveColor: Color,
    textColor: Color,
    activeTextColor: Color
) {
    val steps: Pair<List<String>, Int> = when (run.scenario) {
        Scenario.FULL, Scenario.ROLLOVER -> listOf("Round 1", "Round 2", "Done") to when {
            now >= run.end -> 2
            now >= run.start + ContestPreview.INTERVAL_SECONDS -> 2
            now >= run.start -> 1
            else -> 0
        }
        Scenario.BACKGROUND -> listOf("Wait", "Remind", "Start") to when {
            now >= run.end -> 2
            now >= run.start - 60 -> 1
            else -> 0
        }
        else -> listOf("Preview", "Complete") to if (now >= run.end) 1 else 0
    }
    val (labels, activeIndex) = steps
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val reached = index <= activeIndex
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (reached) activeColor else inactiveColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (index == activeIndex) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (index == activeIndex) activeTextColor else textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthAccordionCard(
    state: DebugState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalIceMotionConfig.current
    val interaction = remember { MutableInteractionSource() }

    val hasBlocked = state.healthChecks.any { it.level == HealthLevel.BLOCKED }
    val warnCount = state.healthChecks.count { it.level == HealthLevel.WARN }

    val statusLabel = when {
        state.healthChecks.isEmpty() -> "Checking"
        hasBlocked -> "Blocked"
        warnCount > 0 -> "$warnCount note${if (warnCount == 1) "" else "s"}"
        else -> "All clear"
    }
    val statusBg = when {
        hasBlocked -> colors.errorContainer
        warnCount > 0 -> colors.tertiaryContainer
        else -> colors.primaryContainer
    }
    val statusFg = when {
        hasBlocked -> colors.onErrorContainer
        warnCount > 0 -> colors.onTertiaryContainer
        else -> colors.onPrimaryContainer
    }
    val statusIcon = when {
        hasBlocked -> Icons.Outlined.ErrorOutline
        warnCount > 0 -> Icons.Outlined.WarningAmber
        else -> Icons.Outlined.VerifiedUser
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = IceMotion.fastSpatial(motion),
        label = "healthChevron"
    )
    val cardCorner by animateDpAsState(
        targetValue = if (expanded) 28.dp else 24.dp,
        animationSpec = IceMotion.fastEffects(motion),
        label = "healthCorner"
    )
    val shape = RoundedCornerShape(cardCorner.coerceAtLeast(0.dp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Tappable summary header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onToggle
                    )
                    .expressivePress(interactionSource = interaction, pressedScale = 0.99f)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "System health",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = state.healthSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LabPill(label = statusLabel, container = statusBg, content = statusFg)
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse details" else "Expand details",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                }

                // Quick at-a-glance status pills
                if (state.healthChecks.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HealthMiniChip(
                            icon = if (state.notificationsReady) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                            label = if (state.notificationsReady) "Alerts on" else "Alerts off",
                            level = if (state.notificationsReady) HealthLevel.OK else HealthLevel.BLOCKED
                        )
                        HealthMiniChip(
                            icon = Icons.Outlined.Alarm,
                            label = if (state.exactAlarmsReady) "Exact" else "Inexact",
                            level = if (state.exactAlarmsReady) HealthLevel.OK else HealthLevel.WARN
                        )
                        HealthMiniChip(
                            icon = if (state.batteryExempt) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryAlert,
                            label = if (state.batteryExempt) "Unrestricted" else "Optimized",
                            level = if (state.batteryExempt) HealthLevel.OK else HealthLevel.WARN
                        )
                        HealthMiniChip(
                            icon = Icons.Outlined.Widgets,
                            label = if (state.hasContestWidget) "Widget on" else "No widget",
                            level = if (state.hasContestWidget) HealthLevel.OK else HealthLevel.WARN
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(IceMotion.defaultEffects(motion)) + fadeIn(IceMotion.defaultEffects(motion)),
                exit = shrinkVertically(IceMotion.fastEffects(motion)) + fadeOut(IceMotion.fastEffects(motion))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.healthChecks.forEach { check ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = check.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(12.dp))
                                val (chipBg, chipFg) = when (check.level) {
                                    HealthLevel.OK -> colors.surfaceContainerHigh to colors.onSurface
                                    HealthLevel.WARN -> colors.tertiaryContainer to colors.onTertiaryContainer
                                    HealthLevel.BLOCKED -> colors.errorContainer to colors.onErrorContainer
                                }
                                Surface(shape = CircleShape, color = chipBg) {
                                    Text(
                                        text = check.value,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = chipFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onRefresh,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Refresh")
                        }
                        TextButton(onClick = onOpenAlarmSettings) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Alarm settings")
                        }
                        TextButton(onClick = onOpenNotificationSettings) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Notifications")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePreviewCard(
    duration: Int,
    elapsed: Int,
    isActive: Boolean,
    enabled: Boolean,
    shape: RoundedCornerShape,
    onElapsedChange: (Int) -> Unit,
    onRun: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalIceMotionConfig.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (isActive) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = IceMotion.fastEffects(motion),
        label = "livePreviewBg"
    )
    val fg = if (isActive) colors.onPrimaryContainer else colors.onSurface
    val muted = if (isActive) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
    val maxOffset = (duration - 1).coerceAtLeast(1)
    val offsetPct = ((elapsed.toFloat() / duration.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 99)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = bg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top tappable row to launch Live countdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressivePress(interactionSource = interaction, enabled = enabled, pressedScale = 0.985f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clickable(
                        enabled = enabled,
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onRun
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) colors.primary else colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = if (isActive) colors.onPrimary else colors.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = Scenario.LIVE.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = fg
                    )
                    Text(
                        text = "Preview notification from the offset below",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                }
                if (isActive) {
                    LabPill(label = "ACTIVE", container = colors.primary, content = colors.onPrimary)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = muted
                    )
                }
            }

            // Embedded start-offset scrubber directly connected to Live countdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Start offset",
                        style = MaterialTheme.typography.labelMedium,
                        color = muted
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isActive) {
                            colors.onPrimaryContainer.copy(alpha = 0.14f).compositeOver(colors.primaryContainer)
                        } else {
                            colors.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = "${clock(elapsed)} / ${clock(duration)} · $offsetPct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                val sliderState = remember(maxOffset) {
                    SliderState(
                        elapsed.toFloat().coerceIn(0f, maxOffset.toFloat()),
                        0,
                        0f..maxOffset.toFloat()
                    )
                }
                LaunchedEffect(elapsed, maxOffset) {
                    val target = elapsed.toFloat().coerceIn(0f, maxOffset.toFloat())
                    if (sliderState.value.roundToInt() != elapsed) {
                        sliderState.value = target
                    }
                }
                Slider(
                    state = sliderState,
                    onValueChange = { onElapsedChange(it.roundToInt()) },
                    enabled = enabled
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "00:00",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = muted
                    )
                    Text(
                        text = clock(maxOffset),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = muted
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenarioRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    isActive: Boolean,
    enabled: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalIceHaptics.current
    val motion = LocalIceMotionConfig.current
    val interaction = remember { MutableInteractionSource() }

    val bg by animateColorAsState(
        targetValue = if (isActive) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = IceMotion.fastEffects(motion),
        label = "scenarioRowBg"
    )
    val fg = if (isActive) colors.onPrimaryContainer else colors.onSurface
    val muted = if (isActive) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress(interactionSource = interaction, enabled = enabled, pressedScale = 0.985f)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button
            ) {
                haptics.click()
                onClick()
            },
        shape = shape,
        color = bg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) colors.primary else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) colors.onPrimary else colors.primary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive) {
                LabPill(label = "ACTIVE", container = colors.primary, content = colors.onPrimary)
            } else {
                Surface(shape = CircleShape, color = colors.surfaceContainerHigh) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    badgeLabel: String,
    badgePositive: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsSectionHeader(title = title)
        LabPill(
            label = badgeLabel,
            container = if (badgePositive) colors.primaryContainer else colors.surfaceContainerHigh,
            content = if (badgePositive) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

@Composable
private fun HealthMiniChip(
    icon: ImageVector,
    label: String,
    level: HealthLevel
) {
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = when (level) {
        HealthLevel.OK -> colors.surfaceContainerHigh to colors.onSurface
        HealthLevel.WARN -> colors.tertiaryContainer to colors.onTertiaryContainer
        HealthLevel.BLOCKED -> colors.errorContainer to colors.onErrorContainer
    }
    val tint = if (level == HealthLevel.OK) colors.primary else fg
    Surface(shape = CircleShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (level == HealthLevel.OK) Icons.Outlined.CheckCircle else icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LabPill(
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold
            ),
            color = content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun clock(seconds: Int): String =
    String.format(java.util.Locale.US, "%02d:%02d", seconds / 60, seconds % 60)

private fun shortDuration(seconds: Int): String = when {
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds}s"
}

package com.savagetomato.ice.ui.contests

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.contestPageUrl
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.formatContestStartDateTime
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalHapticsEnabled
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.theme.IceMotion
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private enum class TimelineBucket(val title: String) {
    LIVE_NOW("Live Now"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    UPCOMING("Upcoming")
}

private data class TimelineSection(
    val bucket: TimelineBucket,
    val items: List<ContestItemUiModel>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContestsRoute(repository: IceRepository) {
    val context = LocalContext.current
    val scheduler = remember(context) {
        ContestNotificationScheduler(context.applicationContext)
    }
    val viewModel: ContestsViewModel = viewModel(
        factory = ContestsViewModel.Factory(repository, scheduler)
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nowSeconds by viewModel.nowSeconds.collectAsStateWithLifecycle()
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()
    var pendingReminderContest by remember { mutableStateOf<Contest?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val contest = pendingReminderContest
        pendingReminderContest = null
        if (granted && contest != null) {
            viewModel.toggleReminder(contest)
        } else if (!granted) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    "Notification permission is required to schedule contest reminders."
                )
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val error = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        viewModel.clearError()
    }

    val handleReminderToggle: (Contest) -> Unit = { contest ->
        if (contest.isReminderScheduled) {
            viewModel.toggleReminder(contest)
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingReminderContest = contest
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleReminder(contest)
        }
    }

    val bottomBarPadding = LocalBottomBarPadding.current
    val linkOpenMode = LocalLinkOpenMode.current

    val visibleContests = remember(uiState.contests, nowSeconds) {
        uiState.contests.filter {
            it.contest.startTimeSeconds + it.contest.durationSeconds > nowSeconds
        }
    }
    val spotlightItem = visibleContests.firstOrNull()
    val activePrimary = MaterialTheme.colorScheme.primary
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val spotlightPalette = remember(uiState.spotlightSeed, activePrimary) {
        selectDistinctSpotlightPalette(
            activePrimary = activePrimary,
            seed = uiState.spotlightSeed
        )
    }
    val spotlightTokens = if (isDarkTheme) spotlightPalette.dark else spotlightPalette.light
    val groupedSections = remember(visibleContests, nowSeconds) {
        val remaining = visibleContests.drop(1)
        if (remaining.isEmpty()) {
            emptyList()
        } else {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val weekEnd = today.plusDays(7)
            val grouped = remaining.groupBy { item ->
                val startSec = item.contest.startTimeSeconds
                if (startSec <= nowSeconds) {
                    TimelineBucket.LIVE_NOW
                } else {
                    val date = Instant.ofEpochSecond(startSec).atZone(zone).toLocalDate()
                    when {
                        !date.isAfter(today) -> TimelineBucket.TODAY
                        !date.isAfter(weekEnd) -> TimelineBucket.THIS_WEEK
                        else -> TimelineBucket.UPCOMING
                    }
                }
            }
            TimelineBucket.entries.mapNotNull { bucket ->
                val items = grouped[bucket].orEmpty()
                if (items.isEmpty()) null else TimelineSection(bucket, items)
            }
        }
    }

    ExpressivePullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomBarPadding + 20.dp
            )
        ) {
            item(key = "header") {
                ContestsTopHeader(
                    leadTimeLabel = uiState.leadTimeLabel,
                    selectedFilter = uiState.selectedFilter,
                    hasCfHandle = uiState.hasCfHandle,
                    hasAcHandle = uiState.hasAcHandle,
                    onSelectFilter = viewModel::setFilter
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (visibleContests.isEmpty() && !uiState.isRefreshing) {
                item(key = "empty") {
                    EmptyContestsCard(selectedFilter = uiState.selectedFilter)
                }
            } else {
                if (spotlightItem != null) {
                    item(key = "spotlight_${spotlightItem.contest.id}") {
                        HeroSpotlightContestCard(
                            item = spotlightItem,
                            nowSeconds = nowSeconds,
                            tokens = spotlightTokens,
                            onRegisterClick = {
                                val targetUrl = if (nowSeconds >= spotlightItem.contest.startTimeSeconds) {
                                    spotlightItem.contest.contestPageUrl()
                                } else {
                                    spotlightItem.contest.registerUrl
                                }
                                openExternalUrl(context, targetUrl, linkOpenMode)
                            },
                            onToggleReminder = { handleReminderToggle(spotlightItem.contest) }
                        )
                    }
                }

                groupedSections.forEach { section ->
                    item(key = "section_header_${section.bucket.name}") {
                        Spacer(modifier = Modifier.height(20.dp))
                        SettingsSectionHeader(
                            title = section.bucket.title,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    itemsIndexed(
                        items = section.items,
                        key = { _, item -> item.contest.id }
                    ) { index, item ->
                        val shape = groupedCardShape(index = index, count = section.items.size)
                        val targetUrl = if (nowSeconds >= item.contest.startTimeSeconds) {
                            item.contest.contestPageUrl()
                        } else {
                            item.contest.registerUrl
                        }
                        GroupedContestRow(
                            item = item,
                            nowSeconds = nowSeconds,
                            shape = shape,
                            onRegisterClick = { openExternalUrl(context, targetUrl, linkOpenMode) },
                            onToggleReminder = { handleReminderToggle(item.contest) }
                        )
                        if (index < section.items.lastIndex) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContestsTopHeader(
    leadTimeLabel: String,
    selectedFilter: PlatformFilter,
    hasCfHandle: Boolean,
    hasAcHandle: Boolean,
    onSelectFilter: (PlatformFilter) -> Unit
) {
    val showSwitcher = (hasCfHandle && hasAcHandle) || (!hasCfHandle && !hasAcHandle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Contests",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Live alerts $leadTimeLabel before start",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (showSwitcher) {
            CompactPlatformConnectedGroup(
                selectedFilter = selectedFilter,
                onSelectFilter = onSelectFilter
            )
        } else {
            val singleLabel = if (hasCfHandle) "Codeforces" else "AtCoder"
            val container = if (hasCfHandle) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            }
            val content = if (hasCfHandle) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onTertiaryContainer
            }
            Surface(
                shape = CircleShape,
                color = container
            ) {
                Text(
                    text = singleLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactPlatformConnectedGroup(
    selectedFilter: PlatformFilter,
    onSelectFilter: (PlatformFilter) -> Unit
) {
    val haptics = LocalIceHaptics.current
    val currentOnSelectFilter by rememberUpdatedState(onSelectFilter)
    val options = listOf(
        PlatformFilter.ALL to "All",
        PlatformFilter.CODEFORCES to "C",
        PlatformFilter.ATCODER to "A"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEachIndexed { index, (filter, label) ->
            val selected = selectedFilter == filter
            val shape = when (index) {
                0 -> RoundedCornerShape(
                    topStart = 20.dp,
                    bottomStart = 20.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp
                )
                options.lastIndex -> RoundedCornerShape(
                    topStart = 6.dp,
                    bottomStart = 6.dp,
                    topEnd = 20.dp,
                    bottomEnd = 20.dp
                )
                else -> RoundedCornerShape(6.dp)
            }
            val bgColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = IceMotion.fastEffects(),
                label = "contestFilterBg_${filter.name}"
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = IceMotion.fastEffects(),
                label = "contestFilterFg_${filter.name}"
            )

            Surface(
                modifier = Modifier
                    .clip(shape)
                    .clickable {
                        haptics.tick()
                        currentOnSelectFilter(filter)
                    },
                shape = shape,
                color = bgColor
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = fgColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroSpotlightContestCard(
    item: ContestItemUiModel,
    nowSeconds: Long,
    tokens: SpotlightPaletteTokens,
    onRegisterClick: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val contest = item.contest
    val context = LocalContext.current
    val timeFormatPref = LocalTimeFormatPreference.current
    var showWarningDetails by rememberSaveable(contest.id) { mutableStateOf(false) }

    val isLive = nowSeconds >= contest.startTimeSeconds
    val countdownTargetSeconds = if (isLive) {
        (contest.startTimeSeconds + contest.durationSeconds - nowSeconds).coerceAtLeast(0L)
    } else {
        (contest.startTimeSeconds - nowSeconds).coerceAtLeast(0L)
    }

    val zonedStart = remember(contest.startTimeSeconds, timeFormatPref) {
        formatContestStartDateTime(context, contest.startTimeSeconds, timeFormatPref)
    }
    val durationText = remember(contest.durationSeconds) {
        formatDuration(contest.durationSeconds)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = tokens.container,
        tonalElevation = 4.dp,
        border = BorderStroke(1.2.dp, tokens.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = tokens.accentBadge
                ) {
                    Text(
                        text = if (isLive) "LIVE NOW" else "NEXT UP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.onAccentBadge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                PlatformPill(
                    platform = contest.platform,
                    fullName = true,
                    containerColorOverride = tokens.chipContainer,
                    contentColorOverride = tokens.onChipContainer
                )

                RatingRangePill(
                    label = item.ratingRangeLabel,
                    containerColor = tokens.chipContainer,
                    contentColor = tokens.onChipContainer
                )

                if (item.isOutOfRange) {
                    OutOfRangePill(onClick = { showWarningDetails = !showWarningDetails })
                }
            }

            Text(
                text = contest.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.onContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = item.isOutOfRange && showWarningDetails && item.warningMessage != null,
                enter = fadeIn(IceMotion.ExpressiveSpring) + expandVertically(),
                exit = fadeOut(IceMotion.ExpressiveSpring) + shrinkVertically()
            ) {
                WarningDetailBox(message = item.warningMessage.orEmpty())
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = tokens.onContainerMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$zonedStart  •  $durationText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.onContainerMuted
                )
            }

            HeroCountdownBlocks(
                remainingSeconds = countdownTargetSeconds,
                isLive = isLive,
                tokens = tokens
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RegisterPillButton(
                    isRegistered = contest.isRegistered,
                    isLive = isLive,
                    onClick = onRegisterClick,
                    containerColorOverride = tokens.primaryAction,
                    contentColorOverride = tokens.onPrimaryAction,
                    disabledContainerOverride = tokens.chipContainer,
                    disabledContentOverride = tokens.onChipContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                )

                MorphingBellButton(
                    checked = contest.isReminderScheduled,
                    enabled = !isLive,
                    size = 50.dp,
                    uncheckedContainerOverride = tokens.bellContainer,
                    uncheckedContentOverride = tokens.onBellContainer,
                    checkedContainerOverride = tokens.bellActiveContainer,
                    checkedContentOverride = tokens.onBellActiveContainer,
                    onClick = onToggleReminder
                )
            }
        }
    }
}

@Composable
private fun HeroCountdownBlocks(
    remainingSeconds: Long,
    isLive: Boolean,
    tokens: SpotlightPaletteTokens
) {
    val days = remainingSeconds / 86_400L
    val hours = (remainingSeconds % 86_400L) / 3600L
    val minutes = (remainingSeconds % 3600L) / 60L
    val seconds = remainingSeconds % 60L

    val segments = if (days > 0L) {
        listOf(
            days to "DAYS",
            hours to "HRS",
            minutes to "MIN",
            seconds to "SEC"
        )
    } else {
        listOf(
            hours to "HRS",
            minutes to "MIN",
            seconds to "SEC"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (isLive) "Ends in" else "Starts in",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.onContainerMuted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            segments.forEachIndexed { index, (value, unit) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.timerTileContainer
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", value),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = tokens.onTimerTile
                        )
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tokens.onTimerTile.copy(alpha = 0.78f)
                        )
                    }
                }
                if (index < segments.lastIndex) {
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentBadge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedContestRow(
    item: ContestItemUiModel,
    nowSeconds: Long,
    shape: RoundedCornerShape,
    onRegisterClick: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val contest = item.contest
    val context = LocalContext.current
    val timeFormatPref = LocalTimeFormatPreference.current
    var showWarningDetails by rememberSaveable(contest.id) { mutableStateOf(false) }

    val isLive = nowSeconds >= contest.startTimeSeconds
    val remainingSeconds = if (isLive) {
        (contest.startTimeSeconds + contest.durationSeconds - nowSeconds).coerceAtLeast(0L)
    } else {
        (contest.startTimeSeconds - nowSeconds).coerceAtLeast(0L)
    }
    val countdownLabel = if (isLive) {
        "LIVE • ${formatCompactCountdown(remainingSeconds)}"
    } else {
        formatCompactCountdown(remainingSeconds)
    }
    val isStartingSoon = !isLive && remainingSeconds in 1L..3600L

    val countdownBg by animateColorAsState(
        targetValue = when {
            isLive -> MaterialTheme.colorScheme.tertiaryContainer
            isStartingSoon -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "rowCountdownBg_${contest.id}"
    )
    val countdownFg by animateColorAsState(
        targetValue = when {
            isLive -> MaterialTheme.colorScheme.onTertiaryContainer
            isStartingSoon -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "rowCountdownFg_${contest.id}"
    )

    val zonedStart = remember(contest.startTimeSeconds, timeFormatPref) {
        formatContestStartDateTime(context, contest.startTimeSeconds, timeFormatPref)
    }
    val durationText = remember(contest.durationSeconds) {
        formatDuration(contest.durationSeconds)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlatformPill(platform = contest.platform, fullName = false)
                    RatingRangePill(label = item.ratingRangeLabel)
                    if (item.isOutOfRange) {
                        OutOfRangePill(onClick = { showWarningDetails = !showWarningDetails })
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = countdownBg
                ) {
                    Text(
                        text = countdownLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = countdownFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = contest.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = item.isOutOfRange && showWarningDetails && item.warningMessage != null,
                enter = fadeIn(IceMotion.ExpressiveSpring) + expandVertically(),
                exit = fadeOut(IceMotion.ExpressiveSpring) + shrinkVertically()
            ) {
                WarningDetailBox(message = item.warningMessage.orEmpty())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$zonedStart • $durationText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphingBellButton(
                        checked = contest.isReminderScheduled,
                        enabled = !isLive,
                        size = 38.dp,
                        onClick = onToggleReminder
                    )

                    RegisterPillButton(
                        isRegistered = contest.isRegistered,
                        isLive = isLive,
                        onClick = onRegisterClick,
                        compact = true,
                        modifier = Modifier.height(38.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphingBellButton(
    checked: Boolean,
    enabled: Boolean,
    size: Dp,
    uncheckedContainerOverride: Color? = null,
    uncheckedContentOverride: Color? = null,
    checkedContainerOverride: Color? = null,
    checkedContentOverride: Color? = null,
    onClick: () -> Unit
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    val cornerRadius by animateDpAsState(
        targetValue = if (checked) 14.dp else size / 2,
        animationSpec = IceMotion.fastEffects(),
        label = "bellCornerRadius"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.04f else 1f,
        animationSpec = IceMotion.ExpressiveSpring,
        label = "bellScale"
    )
    val defaultUncheckedContainer = uncheckedContainerOverride ?: MaterialTheme.colorScheme.surfaceContainerHighest
    val defaultUncheckedContent = uncheckedContentOverride ?: MaterialTheme.colorScheme.onSurfaceVariant
    val defaultCheckedContainer = checkedContainerOverride ?: MaterialTheme.colorScheme.primaryContainer
    val defaultCheckedContent = checkedContentOverride ?: MaterialTheme.colorScheme.onPrimaryContainer

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> defaultUncheckedContainer.copy(alpha = 0.5f)
            checked -> defaultCheckedContainer
            else -> defaultUncheckedContainer
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bellContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> defaultUncheckedContent.copy(alpha = 0.45f)
            checked -> defaultCheckedContent
            else -> defaultUncheckedContent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bellContent"
    )

    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))
    Surface(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(shape)
            .clickable(enabled = enabled) {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
        shape = shape,
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (checked) {
                    Icons.Filled.NotificationsActive
                } else {
                    Icons.Outlined.NotificationsNone
                },
                contentDescription = when {
                    !enabled -> "Contest already started"
                    checked -> "Cancel contest reminder"
                    else -> "Schedule contest reminder"
                },
                tint = contentColor,
                modifier = Modifier.size(if (size >= 48.dp) 22.dp else 19.dp)
            )
        }
    }
}

@Composable
private fun RegisterPillButton(
    isRegistered: Boolean,
    isLive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null,
    disabledContainerOverride: Color? = null,
    disabledContentOverride: Color? = null
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val label = when {
        isRegistered -> "Registered"
        isLive -> "Open"
        else -> "Register"
    }

    Button(
        onClick = {
            if (hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        enabled = !isRegistered,
        shape = CircleShape,
        modifier = modifier,
        contentPadding = if (compact) {
            PaddingValues(horizontal = 14.dp, vertical = 0.dp)
        } else {
            PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColorOverride ?: if (isLive) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.primary
            },
            contentColor = contentColorOverride ?: if (isLive) {
                MaterialTheme.colorScheme.onTertiary
            } else {
                MaterialTheme.colorScheme.onPrimary
            },
            disabledContainerColor = disabledContainerOverride ?: MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = disabledContentOverride ?: MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        if (isRegistered) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
        if (!isRegistered) {
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
    }
}

@Composable
private fun PlatformPill(
    platform: Platform,
    fullName: Boolean,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null
) {
    val monogram = when (platform) {
        Platform.CODEFORCES -> "CF"
        Platform.ATCODER -> "AC"
    }
    val label = when (platform) {
        Platform.CODEFORCES -> "Codeforces"
        Platform.ATCODER -> "AtCoder"
    }
    val containerColor = containerColorOverride ?: when (platform) {
        Platform.CODEFORCES -> MaterialTheme.colorScheme.primaryContainer
        Platform.ATCODER -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = contentColorOverride ?: when (platform) {
        Platform.CODEFORCES -> MaterialTheme.colorScheme.onPrimaryContainer
        Platform.ATCODER -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = monogram,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = contentColor
            )
            if (fullName) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun RatingRangePill(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun OutOfRangePill(onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Out of rating range",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "Out of range",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun WarningDetailBox(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun EmptyContestsCard(selectedFilter: PlatformFilter) {
    val platformText = when (selectedFilter) {
        PlatformFilter.ALL -> "upcoming"
        PlatformFilter.CODEFORCES -> "Codeforces"
        PlatformFilter.ATCODER -> "AtCoder"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "No $platformText contests found",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pull down to refresh the contest schedule.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatDuration(durationSeconds: Long): String {
    val totalMinutes = (durationSeconds / 60L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

private fun formatCompactCountdown(remainingSeconds: Long): String {
    if (remainingSeconds <= 0L) return "00:00:00"
    val days = remainingSeconds / 86_400L
    val hours = (remainingSeconds % 86_400L) / 3600L
    val minutes = (remainingSeconds % 3600L) / 60L
    val seconds = remainingSeconds % 60L
    return if (days > 0L) {
        String.format(Locale.US, "%dd %02dh %02dm", days, hours, minutes)
    } else {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }
}

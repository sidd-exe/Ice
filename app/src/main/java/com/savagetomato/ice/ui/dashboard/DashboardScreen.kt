package com.savagetomato.ice.ui.dashboard

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.components.formatShortSyncTimestamp
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalHapticsEnabled
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.expressivePress
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingRed
import java.time.LocalDate

@Composable
fun DashboardRoute(
    repository: IceRepository,
    onNavigateToSettings: () -> Unit,
    onNavigateToContests: () -> Unit = {},
    onOpenPlatformInsights: (Platform) -> Unit = {},
    cardModifier: (Platform) -> Modifier = { Modifier }
) {
    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nowSeconds by viewModel.nowSeconds.collectAsStateWithLifecycle()

    DashboardScreen(
        uiState = uiState,
        nowSeconds = nowSeconds,
        onSelectFilter = viewModel::selectFilter,
        onRefresh = viewModel::refresh,
        onSelectDay = viewModel::selectDay,
        onSelectRatingHeatmapDate = viewModel::selectRatingHeatmapDate,
        onSelectRatingPoint = viewModel::selectRatingPoint,
        onDismissError = viewModel::dismissError,
        onDismissContestBanner = viewModel::dismissContestBanner,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToContests = onNavigateToContests,
        onOpenPlatformInsights = onOpenPlatformInsights,
        cardModifier = cardModifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    nowSeconds: Long,
    onSelectFilter: (PlatformFilter) -> Unit,
    onRefresh: () -> Unit,
    onSelectDay: (com.savagetomato.ice.domain.model.ActivityDay?) -> Unit,
    onSelectRatingHeatmapDate: (LocalDate?) -> Unit,
    onSelectRatingPoint: (com.savagetomato.ice.domain.model.RatingPoint?) -> Unit,
    onDismissError: () -> Unit,
    onDismissContestBanner: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToContests: () -> Unit,
    onOpenPlatformInsights: (Platform) -> Unit = {},
    cardModifier: (Platform) -> Modifier = { Modifier }
) {
    val data = uiState.dashboardData
    val hasNoHandles = data != null && data.cfHandle.isBlank() && data.acHandle.isBlank()
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbarHostState = LocalSnackbarHostState.current

    LaunchedEffect(uiState.errorMessage) {
        val error = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        onDismissError()
    }

    val scrollState = rememberScrollState()

    ExpressivePullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomBarPadding + 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DashboardHeader(
                data = data,
                selectedFilter = uiState.selectedFilter,
                onSelectFilter = onSelectFilter
            )

            if (hasNoHandles) {
                EmptyHandlesHeroCard(onNavigateToSettings = onNavigateToSettings)
            } else if (data != null) {
                HeroRatingShowcase(
                    data = data,
                    selectedFilter = uiState.selectedFilter,
                    onOpenPlatformInsights = onOpenPlatformInsights,
                    cardModifier = cardModifier
                )

                BentoQuickStatsRow(
                    totalSolvedCount = uiState.totalSolvedCount,
                    solvedThisMonthCount = uiState.solvedThisMonthCount,
                    activeDaysCount = uiState.activeDaysCount,
                    maxStreakDays = uiState.maxStreakDays,
                    ratedContestsCount = uiState.ratedContestsCount,
                    selectedFilter = uiState.selectedFilter
                )

                val bannerContest = uiState.highlightedContest
                val showBanner = bannerContest != null &&
                    bannerContest.id != uiState.dismissedBannerContestId &&
                    (nowSeconds < bannerContest.startTimeSeconds + bannerContest.durationSeconds)
                if (showBanner) {
                    UpcomingContestBanner(
                        contest = bannerContest,
                        nowSeconds = nowSeconds,
                        onClick = onNavigateToContests,
                        onDismiss = { onDismissContestBanner(bannerContest.id) }
                    )
                }

                ActivityHeatmapCard(
                    activityDays = uiState.filteredActivityDays,
                    selectedDay = uiState.selectedDay,
                    selectedDayHighestRating = uiState.selectedDayHighestRating,
                    onSelectDay = onSelectDay
                )

                RatingProgressionCard(
                    ratingHistory = uiState.filteredRatingHistory,
                    selectedFilter = uiState.selectedFilter,
                    selectedPoint = uiState.selectedRatingPoint,
                    highlightedDate = uiState.selectedDay?.takeIf { it.participatedInContest }?.date,
                    onSelectPoint = onSelectRatingPoint
                )

                RatingHeatmapCard(
                    activityDays = uiState.filteredActivityDays,
                    solvedProblemsByDate = uiState.solvedProblemsByDate,
                    selectedDate = uiState.selectedRatingHeatmapDate,
                    onSelectDate = onSelectRatingHeatmapDate
                )

                SolvedBreakdownCard(
                    cfBuckets = uiState.cfRatingBuckets,
                    acBuckets = uiState.acRatingBuckets,
                    solvedProblems = uiState.filteredSolvedProblems,
                    selectedFilter = uiState.selectedFilter
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    data: DashboardData?,
    selectedFilter: PlatformFilter,
    onSelectFilter: (PlatformFilter) -> Unit
) {
    val context = LocalContext.current
    val timeFormatPref = LocalTimeFormatPreference.current
    val cfHandle = data?.cfHandle?.trim().orEmpty()
    val acHandle = data?.acHandle?.trim().orEmpty()
    val bothConnected = cfHandle.isNotBlank() && acHandle.isNotBlank()
    val singleHandle = when {
        cfHandle.isNotBlank() && acHandle.isBlank() -> cfHandle
        acHandle.isNotBlank() && cfHandle.isBlank() -> acHandle
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "ice",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            val syncText = data?.lastSyncedMillis?.let { millis ->
                "Updated ${formatShortSyncTimestamp(context, millis, timeFormatPref)}"
            } ?: "Competitive programming stats"
            Text(
                text = syncText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (bothConnected) {
            Spacer(modifier = Modifier.width(12.dp))
            DashboardPlatformConnectedGroup(
                selectedFilter = selectedFilter,
                onSelectFilter = onSelectFilter
            )
        } else if (singleHandle != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "@$singleHandle",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardPlatformConnectedGroup(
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

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { index, (filter, label) ->
                val selected = selectedFilter == filter
                val interactionSource = remember(filter) { MutableInteractionSource() }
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
                    label = "dashFilterBg_${filter.name}"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = IceMotion.fastEffects(),
                    label = "dashFilterFg_${filter.name}"
                )

                Surface(
                    onClick = {
                        haptics.tick()
                        currentOnSelectFilter(filter)
                    },
                    interactionSource = interactionSource,
                    modifier = Modifier.clip(shape),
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
                            color = fgColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHandlesHeroCard(
    onNavigateToSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier.padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Track your competitive edge",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Connect your Codeforces and AtCoder handles to visualize your rating progression, daily practice heatmap, and solved problem breakdown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onNavigateToSettings,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Configure Handles",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private data class HeroCardEntry(
    val platform: Platform,
    val handle: String,
    val profile: PlatformProfile?,
    val lastDelta: Int?,
    val recentPoints: List<RatingPoint>,
    val totalContests: Int,
    val solvedCount: Int
)

@Composable
private fun HeroRatingShowcase(
    data: DashboardData,
    selectedFilter: PlatformFilter,
    onOpenPlatformInsights: (Platform) -> Unit,
    cardModifier: (Platform) -> Modifier
) {
    val showCf = data.cfHandle.isNotBlank() && selectedFilter != PlatformFilter.ATCODER
    val showAc = data.acHandle.isNotBlank() && selectedFilter != PlatformFilter.CODEFORCES

    val cfPoints = remember(data.ratingHistory) {
        data.ratingHistory
            .filter { it.platform == Platform.CODEFORCES }
            .sortedBy { it.timestampSeconds }
    }
    val acPoints = remember(data.ratingHistory) {
        data.ratingHistory
            .filter { it.platform == Platform.ATCODER }
            .sortedBy { it.timestampSeconds }
    }
    val cfSolvedCount = remember(data.cfProfile, data.solvedProblems) {
        data.cfProfile?.solvedCount ?: data.solvedProblems.count { it.platform == Platform.CODEFORCES }
    }
    val acSolvedCount = remember(data.acProfile, data.solvedProblems) {
        data.acProfile?.solvedCount ?: data.solvedProblems.count { it.platform == Platform.ATCODER }
    }

    val entries = buildList {
        if (showCf) {
            add(
                HeroCardEntry(
                    platform = Platform.CODEFORCES,
                    handle = data.cfProfile?.handle ?: data.cfHandle,
                    profile = data.cfProfile,
                    lastDelta = cfPoints.lastOrNull()?.let { it.newRating - it.oldRating },
                    recentPoints = cfPoints.takeLast(10),
                    totalContests = cfPoints.size,
                    solvedCount = cfSolvedCount
                )
            )
        }
        if (showAc) {
            add(
                HeroCardEntry(
                    platform = Platform.ATCODER,
                    handle = data.acProfile?.handle ?: data.acHandle,
                    profile = data.acProfile,
                    lastDelta = acPoints.lastOrNull()?.let { it.newRating - it.oldRating },
                    recentPoints = acPoints.takeLast(10),
                    totalContests = acPoints.size,
                    solvedCount = acSolvedCount
                )
            )
        }
    }

    val isMultiPlatform = entries.size > 1
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        entries.forEachIndexed { index, entry ->
            val cardShape = when {
                !isMultiPlatform -> RoundedCornerShape(28.dp)
                index == 0 -> RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 6.dp,
                    bottomEnd = 6.dp
                )
                index == entries.lastIndex -> RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 6.dp,
                    bottomStart = 28.dp,
                    bottomEnd = 28.dp
                )
                else -> RoundedCornerShape(6.dp)
            }
            EditorialHeroRatingCard(
                entry = entry,
                shape = cardShape,
                showPlatformSolvedMicroStat = isMultiPlatform,
                onClick = { onOpenPlatformInsights(entry.platform) },
                modifier = cardModifier(entry.platform)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialHeroRatingCard(
    entry: HeroCardEntry,
    shape: RoundedCornerShape,
    showPlatformSolvedMicroStat: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val haptics = LocalIceHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val platform = entry.platform
    val handle = entry.handle
    val profile = entry.profile
    val lastDelta = entry.lastDelta

    val rating = profile?.rating
    val maxRating = profile?.maxRating
    val rankLabel = profile?.rank?.replaceFirstChar { it.uppercase() } ?: "Unrated"

    val isCf = platform == Platform.CODEFORCES
    val pillContainer = if (isCf) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val pillContent = if (isCf) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    val accentColor = if (isCf) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val monogram = if (isCf) "CF" else "AC"
    val profileUrl = if (isCf) {
        "https://codeforces.com/profile/$handle"
    } else {
        "https://atcoder.jp/users/$handle"
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val tierProgress = remember(platform, rating) {
        rating?.let { nextTierProgress(platform, it) }
    }

    Surface(
        onClick = {
            haptics.click()
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(
                interactionSource = interactionSource,
                pressedScale = 0.97f
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Editorial Typography Stack
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Eyebrow row: compact platform pill + clickable @handle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pillContainer
                    ) {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = pillContent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "@$handle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { openExternalUrl(context, profileUrl, linkOpenMode) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                // Sculptural Rating Display + inline baseline Delta chip
                val isCompactScreen = LocalConfiguration.current.screenWidthDp < 390
                val ratingStr = rating?.toString() ?: "—"
                val ratingFontSize = when {
                    isCompactScreen && ratingStr.length >= 4 -> 42.sp
                    isCompactScreen -> 48.sp
                    ratingStr.length >= 4 -> 50.sp
                    else -> 54.sp
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ratingStr,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = ratingFontSize,
                            lineHeight = (ratingFontSize.value + 2f).sp,
                            letterSpacing = (-1.5).sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline()
                    )

                    if (lastDelta != null) {
                        val deltaText = if (lastDelta > 0) "+$lastDelta" else "$lastDelta"
                        val deltaIcon = when {
                            lastDelta > 0 -> Icons.AutoMirrored.Rounded.TrendingUp
                            lastDelta < 0 -> Icons.AutoMirrored.Rounded.TrendingDown
                            else -> Icons.AutoMirrored.Rounded.TrendingFlat
                        }
                        val deltaBg = when {
                            lastDelta > 0 -> RatingGreen.copy(alpha = if (isDark) 0.22f else 0.14f)
                            lastDelta < 0 -> RatingRed.copy(alpha = if (isDark) 0.22f else 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                        val deltaFg = when {
                            lastDelta > 0 -> if (isDark) Color(0xFF81E694) else Color(0xFF0A6E22)
                            lastDelta < 0 -> if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = CircleShape,
                            color = deltaBg,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = deltaIcon,
                                    contentDescription = null,
                                    tint = deltaFg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = deltaFg,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Rank & Peak Footer (never truncates rank name)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rankLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (maxRating != null) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Peak $maxRating",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Right Column: Mini Recent-Form Sparkline + Next-Tier Progress + Micro-stat
            HeroRightMetricsColumn(
                recentPoints = entry.recentPoints,
                totalContests = entry.totalContests,
                solvedCount = entry.solvedCount,
                tierProgress = tierProgress,
                accentColor = accentColor,
                showPlatformSolvedMicroStat = showPlatformSolvedMicroStat
            )
        }
    }
}

@Composable
private fun HeroRightMetricsColumn(
    recentPoints: List<RatingPoint>,
    totalContests: Int,
    solvedCount: Int,
    tierProgress: TierProgress?,
    accentColor: Color,
    showPlatformSolvedMicroStat: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(114.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (recentPoints.size >= 2) {
            MiniRatingSparkline(
                points = recentPoints,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
        } else {
            Text(
                text = "$totalContests rated",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val targetLabel = when {
                tierProgress == null -> "Unrated"
                tierProgress.isPeak -> "Max Tier"
                else -> "+${tierProgress.pointsRemaining} → ${tierProgress.nextTierShortName}"
            }
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { tierProgress?.fraction ?: 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }

        if (showPlatformSolvedMicroStat) {
            val contestWord = if (totalContests == 1) "contest" else "contests"
            val microLabel = if (totalContests > 0) {
                "$solvedCount solved • $totalContests $contestWord"
            } else {
                "$solvedCount solved"
            }
            Text(
                text = microLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniRatingSparkline(
    points: List<RatingPoint>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minRating = points.minOf { it.newRating }
        val maxRating = points.maxOf { it.newRating }
        val span = (maxRating - minRating).coerceAtLeast(1)

        val padX = 3.dp.toPx()
        val padY = 4.dp.toPx()
        val usableW = (size.width - padX * 2).coerceAtLeast(1f)
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)

        val coords = points.mapIndexed { idx, pt ->
            val x = padX + (idx.toFloat() / (points.size - 1).toFloat()) * usableW
            val yFrac = if (maxRating == minRating) {
                0.5f
            } else {
                (pt.newRating - minRating).toFloat() / span.toFloat()
            }
            val y = padY + usableH * (1f - yFrac)
            androidx.compose.ui.geometry.Offset(x, y)
        }

        val areaPath = Path().apply {
            moveTo(coords.first().x, size.height)
            coords.forEach { pos -> lineTo(pos.x, pos.y) }
            lineTo(coords.last().x, size.height)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                startY = padY,
                endY = size.height
            )
        )

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                lineTo(coords[i].x, coords[i].y)
            }
        }
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val latest = coords.last()
        drawCircle(
            color = accentColor.copy(alpha = 0.24f),
            radius = 5.dp.toPx(),
            center = latest
        )
        drawCircle(
            color = accentColor,
            radius = 2.8.dp.toPx(),
            center = latest
        )
    }
}

private data class TierProgress(
    val fraction: Float,
    val pointsRemaining: Int,
    val nextTierShortName: String,
    val isPeak: Boolean = false
)

private fun nextTierProgress(platform: Platform, rating: Int): TierProgress {
    val tiers = when (platform) {
        Platform.CODEFORCES -> listOf(
            0 to "Newbie",
            1200 to "Pupil",
            1400 to "Specialist",
            1600 to "Expert",
            1900 to "Cand. Master",
            2100 to "Master",
            2300 to "Int. Master",
            2400 to "Grandmaster",
            2600 to "Int. GM",
            3000 to "Legendary GM"
        )
        Platform.ATCODER -> listOf(
            0 to "Gray",
            400 to "Brown",
            800 to "Green",
            1200 to "Cyan",
            1600 to "Blue",
            2000 to "Yellow",
            2400 to "Orange",
            2800 to "Red"
        )
    }

    val nextIdx = tiers.indexOfFirst { it.first > rating }
    if (nextIdx <= 0) {
        return TierProgress(
            fraction = 1f,
            pointsRemaining = 0,
            nextTierShortName = tiers.last().second,
            isPeak = true
        )
    }
    val prevFloor = tiers[nextIdx - 1].first
    val (nextThreshold, nextName) = tiers[nextIdx]
    val span = (nextThreshold - prevFloor).coerceAtLeast(1)
    val fraction = ((rating - prevFloor).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val ptsLeft = (nextThreshold - rating).coerceAtLeast(1)
    return TierProgress(
        fraction = fraction,
        pointsRemaining = ptsLeft,
        nextTierShortName = nextName
    )
}

@Composable
private fun BentoQuickStatsRow(
    totalSolvedCount: Int,
    solvedThisMonthCount: Int,
    activeDaysCount: Int,
    maxStreakDays: Int,
    ratedContestsCount: Int,
    selectedFilter: PlatformFilter
) {
    val solvedSubLabel = if (solvedThisMonthCount > 0) {
        "+$solvedThisMonthCount this mo"
    } else {
        when (selectedFilter) {
            PlatformFilter.ALL -> "All platforms"
            PlatformFilter.CODEFORCES -> "Codeforces"
            PlatformFilter.ATCODER -> "AtCoder"
        }
    }

    val cloverPolygon = remember {
        RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.56f,
            rounding = CornerRounding(0.45f),
            innerRounding = CornerRounding(0.28f)
        ).normalized()
    }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tile 1 (~55% weight): Problems Solved with soft polygon clover badge
        Surface(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val badgeBg = MaterialTheme.colorScheme.primaryContainer
                val badgeFg = MaterialTheme.colorScheme.onPrimaryContainer
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        androidPath.reset()
                        cloverPolygon.toPath(path = androidPath)
                        androidPath.computeBounds(rectF, true)
                        val maxDim = maxOf(rectF.width(), rectF.height()).coerceAtLeast(1e-4f)
                        val scale = size.minDimension / maxDim
                        matrix.reset()
                        matrix.postTranslate(-rectF.centerX(), -rectF.centerY())
                        matrix.postScale(scale, scale)
                        matrix.postTranslate(center.x, center.y)
                        androidPath.transform(matrix)
                        drawPath(path = androidPath.asComposePath(), color = badgeBg)
                    }
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = totalSolvedCount.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Solved",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = solvedSubLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Tile 2 (~45% weight): Streak & Momentum
        Surface(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${activeDaysCount}d",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "${maxStreakDays}d streak",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$ratedContestsCount contests",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingContestBanner(
    contest: Contest,
    nowSeconds: Long,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLive = nowSeconds >= contest.startTimeSeconds
    val remaining = if (isLive) {
        (contest.startTimeSeconds + contest.durationSeconds - nowSeconds).coerceAtLeast(0L)
    } else {
        (contest.startTimeSeconds - nowSeconds).coerceAtLeast(0L)
    }

    val statusLabel = if (isLive) "LIVE" else "NEXT UP"
    val statusContainer = if (isLive) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val statusContent = if (isLive) {
        MaterialTheme.colorScheme.onTertiary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    val isCf = contest.platform == Platform.CODEFORCES
    val platformContainer = if (isCf) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val platformContent = if (isCf) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    val countdownStr = formatBannerCountdown(remaining, isLive)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = statusContainer.copy(alpha = 0.25f)
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = statusContainer) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = statusContent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = platformContainer) {
                        Text(
                            text = if (isCf) "CF" else "AC",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = platformContent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss contest banner",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = contest.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = countdownStr,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isLive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun formatBannerCountdown(seconds: Long, isLive: Boolean): String {
    val prefix = if (isLive) "Ends in " else "Starts in "
    val days = seconds / 86400L
    val hours = (seconds % 86400L) / 3600L
    val mins = (seconds % 3600L) / 60L
    val secs = seconds % 60L
    return when {
        days > 0L -> "${prefix}${days}d ${hours}h ${mins}m"
        hours > 0L -> "${prefix}${hours}h ${mins}m ${secs}s"
        else -> "${prefix}${mins}m ${secs}s"
    }
}

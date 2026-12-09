package com.savagetomato.ice.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingRed
import com.savagetomato.ice.ui.theme.expressivePress
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PlatformInsightsRoute(
    platform: Platform,
    repository: IceRepository,
    onBack: () -> Unit,
    sharedModifier: Modifier = Modifier
) {
    val viewModel: PlatformInsightsViewModel = viewModel(
        key = "platform_insights_${platform.name}",
        factory = PlatformInsightsViewModel.Factory(platform, repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PlatformInsightsScreen(
        uiState = uiState,
        onSelectTimeframe = viewModel::selectTimeframe,
        onSyncTagCatalog = viewModel::syncTagCatalog,
        onBack = onBack,
        sharedModifier = sharedModifier
    )
}

@Composable
fun PlatformInsightsScreen(
    uiState: PlatformInsightsUiState,
    onSelectTimeframe: (InsightsTimeframe) -> Unit,
    onSyncTagCatalog: () -> Unit,
    onBack: () -> Unit,
    sharedModifier: Modifier = Modifier
) {
    val haptics = LocalIceHaptics.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val isCf = uiState.platform == Platform.CODEFORCES
    val platformTitle = if (isCf) "Codeforces Insights" else "AtCoder Insights"
    val accentColor = if (isCf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomBarPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.click()
                        onBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = platformTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        item(key = "hero_header") {
            InsightsHeroHeaderCard(
                uiState = uiState,
                accentColor = accentColor,
                modifier = sharedModifier
            )
        }

        item(key = "timeframe_breakdown") {
            TimeframeBreakdownCard(
                uiState = uiState,
                accentColor = accentColor,
                onSelectTimeframe = { tf ->
                    haptics.tick()
                    onSelectTimeframe(tf)
                }
            )
        }

        item(key = "percentile_card") {
            EstimatedPercentileCard(
                percentile = uiState.estimatedPercentile,
                platform = uiState.platform,
                accentColor = accentColor
            )
        }

        item(key = "difficulty_and_consistency") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DifficultyMasteryCard(
                    platform = uiState.platform,
                    mastery = uiState.difficultyMastery,
                    accentColor = accentColor
                )
                ConsistencyMomentumCard(
                    consistency = uiState.consistency
                )
            }
        }

        item(key = "contest_performance") {
            ContestPerformanceCard(
                performance = uiState.contestPerformance,
                accentColor = accentColor
            )
        }

        if (uiState.platform == Platform.CODEFORCES) {
            item(key = "tag_strengths") {
                TagStrengthsGrowthCard(
                    tagInsights = uiState.tagInsights,
                    isSyncing = uiState.isSyncingCatalog,
                    onSyncCatalog = {
                        haptics.click()
                        onSyncTagCatalog()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightsHeroHeaderCard(
    uiState: PlatformInsightsUiState,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val haptics = LocalIceHaptics.current
    val isCf = uiState.platform == Platform.CODEFORCES
    val monogram = if (isCf) "CF" else "AC"
    val platformName = if (isCf) "Codeforces" else "AtCoder"
    val pillContainer = if (isCf) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    val pillContent = if (isCf) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Platform badge + clickable @handle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = CircleShape, color = pillContainer) {
                        Text(
                            text = monogram,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = pillContent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = platformName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.handle.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.click()
                                openExternalUrl(context, uiState.profileUrl, linkOpenMode)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "@${uiState.handle}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open profile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // Large tabular rating + last delta chip
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = uiState.rating?.toString() ?: "—",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 56.sp,
                        lineHeight = 58.sp,
                        letterSpacing = (-1.5).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.alignByBaseline()
                )

                val delta = uiState.lastDelta
                if (delta != null) {
                    val deltaText = if (delta > 0) "+$delta" else "$delta"
                    val deltaIcon = when {
                        delta > 0 -> Icons.AutoMirrored.Rounded.TrendingUp
                        delta < 0 -> Icons.AutoMirrored.Rounded.TrendingDown
                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                    }
                    val deltaBg = when {
                        delta > 0 -> RatingGreen.copy(alpha = if (isDark) 0.22f else 0.14f)
                        delta < 0 -> RatingRed.copy(alpha = if (isDark) 0.22f else 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    val deltaFg = when {
                        delta > 0 -> if (isDark) Color(0xFF81E694) else Color(0xFF0A6E22)
                        delta < 0 -> if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = deltaBg,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = deltaIcon,
                                contentDescription = null,
                                tint = deltaFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = deltaFg
                            )
                        }
                    }
                }
            }

            // Full rank name + Peak rating
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiState.rankName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
                if (uiState.maxRating != null) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Peak ${uiState.maxRating}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Full Next-Tier Progress Bar
            val tier = uiState.tierProgress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            tier == null -> "Unrated"
                            tier.isPeak -> "Highest tier reached"
                            else -> "Next: ${tier.nextTierName}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = when {
                            tier == null -> "—"
                            tier.isPeak -> "Max Tier"
                            else -> "+${tier.pointsRemaining} pts to go"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor
                    )
                }
                val animatedProgress by animateFloatAsState(
                    targetValue = tier?.fraction ?: 0f,
                    animationSpec = IceMotion.defaultEffects(LocalIceMotionConfig.current),
                    label = "hero_tier_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun TimeframeBreakdownCard(
    uiState: PlatformInsightsUiState,
    accentColor: Color,
    onSelectTimeframe: (InsightsTimeframe) -> Unit
) {
    val motionConfig = LocalIceMotionConfig.current
    val options = remember {
        InsightsTimeframe.entries.map { it to it.label }
    }
    val selectedMetrics = uiState.selectedMetrics

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Timeframe Breakdown",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            ConnectedButtonGroup(
                options = options,
                selected = uiState.selectedTimeframe,
                onSelect = onSelectTimeframe,
                showCheckIcon = false
            )

            // Animated tabular numeric counters for selected window
            AnimatedContent(
                targetState = selectedMetrics,
                transitionSpec = {
                    (fadeIn(IceMotion.fastEffects(motionConfig)) +
                        slideInVertically(IceMotion.fastSpatial(motionConfig)) { it / 5 }) togetherWith
                        (fadeOut(IceMotion.fastEffects(motionConfig)) +
                            slideOutVertically(IceMotion.fastEffects(motionConfig)) { -it / 5 })
                },
                label = "timeframe_metrics_content"
            ) { metrics ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeframeMetricTile(
                            label = "Active Days",
                            value = metrics.activeDays.toString(),
                            subtitle = "${metrics.activePercent}% of ${metrics.windowDays}d",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            valueColor = accentColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        TimeframeMetricTile(
                            label = "Problems Solved",
                            value = metrics.solvedCount.toString(),
                            subtitle = "${String.format(Locale.US, "%.1f", metrics.avgPerWeek)} / wk avg",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeframeMetricTile(
                            label = "Rated Contests",
                            value = metrics.ratedContests.toString(),
                            subtitle = if (metrics.timeframe == InsightsTimeframe.ALL) "All-time" else "In ${metrics.timeframe.label}",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        val deltaStr = when {
                            metrics.netRatingDelta > 0 -> "+${metrics.netRatingDelta}"
                            else -> metrics.netRatingDelta.toString()
                        }
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        val deltaColor = when {
                            metrics.netRatingDelta > 0 -> if (isDark) Color(0xFF81E694) else Color(0xFF0A6E22)
                            metrics.netRatingDelta < 0 -> if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        TimeframeMetricTile(
                            label = "Net Rating Δ",
                            value = deltaStr,
                            subtitle = if (metrics.ratedContests > 0) "Across ${metrics.ratedContests} rated" else "No rated contests",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            valueColor = deltaColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // All-Timeframes Comparison Strip
            AllTimeframesComparisonStrip(
                allMetrics = uiState.allTimeframeMetrics,
                selectedTimeframe = uiState.selectedTimeframe,
                accentColor = accentColor
            )
        }
    }
}

@Composable
private fun TimeframeMetricTile(
    label: String,
    value: String,
    subtitle: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AllTimeframesComparisonStrip(
    allMetrics: Map<InsightsTimeframe, TimeframeMetrics>,
    selectedTimeframe: InsightsTimeframe,
    accentColor: Color
) {
    val ordered = remember(allMetrics) {
        InsightsTimeframe.entries.mapNotNull { tf -> allMetrics[tf] }
    }
    if (ordered.isEmpty()) return

    val maxActive = ordered.maxOf { it.activeDays }.coerceAtLeast(1)
    val maxSolved = ordered.maxOf { it.solvedCount }.coerceAtLeast(1)
    val activeColor = accentColor
    val solvedColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All-Timeframes Comparison",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = activeColor, label = "Active d")
                    LegendDot(color = solvedColor, label = "Solved")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ordered.forEach { metrics ->
                    val isSelected = metrics.timeframe == selectedTimeframe
                    val activeFrac = (metrics.activeDays.toFloat() / maxActive.toFloat()).coerceIn(0.06f, 1f)
                    val solvedFrac = (metrics.solvedCount.toFloat() / maxSolved.toFloat()).coerceIn(0.06f, 1f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                                else Color.Transparent
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight(activeFrac)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isSelected) activeColor else activeColor.copy(alpha = 0.55f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight(solvedFrac)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isSelected) solvedColor else solvedColor.copy(alpha = 0.55f))
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${metrics.activeDays}/${metrics.solvedCount}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = metrics.timeframe.comparisonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            ),
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EstimatedPercentileCard(
    percentile: EstimatedPercentile?,
    platform: Platform,
    accentColor: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val animatedFraction by animateFloatAsState(
        targetValue = percentile?.gaugeFraction ?: 0f,
        animationSpec = IceMotion.slowEffects(LocalIceMotionConfig.current),
        label = "percentile_gauge"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Expressive semicircular / arc percentile gauge
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 9.dp.toPx()
                    val pad = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = trackColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (percentile != null) {
                        drawArc(
                            color = accentColor,
                            startAngle = 140f,
                            sweepAngle = 260f * animatedFraction,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    if (percentile != null) {
                        val beatPct = (100.0 - percentile.topPercent).roundToInt().coerceIn(1, 99)
                        Text(
                            text = "${beatPct}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Global Standing",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Estimated",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = percentile?.formattedLabel
                        ?: "Participate in a rated ${if (platform == Platform.CODEFORCES) "Codeforces" else "AtCoder"} contest to estimate standing",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (percentile != null) {
                    Text(
                        text = percentile.encouragement,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DifficultyMasteryCard(
    platform: Platform,
    mastery: DifficultyMasteryInsights,
    accentColor: Color
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val haptics = LocalIceHaptics.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Difficulty & Mastery",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Average Solved",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = mastery.averageRating?.toString() ?: "—",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Median Difficulty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = mastery.medianRating?.toString() ?: "—",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val highest = mastery.highestProblem
            val highestUrl = mastery.highestProblemUrl
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    if (highestUrl != null) {
                        haptics.click()
                        openExternalUrl(context, highestUrl, linkOpenMode)
                    }
                },
                enabled = highest != null && highestUrl != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .expressivePress(
                        interactionSource = interactionSource,
                        enabled = highest != null && highestUrl != null,
                        pressedScale = 0.98f
                    ),
                shape = RoundedCornerShape(18.dp),
                color = if (platform == Platform.CODEFORCES) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                },
                interactionSource = interactionSource
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Highest Rated Problem Solved",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = highest?.problemName ?: "No rated problems solved yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (highest?.rating != null) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor
                        ) {
                            Text(
                                text = highest.rating.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (highestUrl != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open problem",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsistencyMomentumCard(
    consistency: ConsistencyInsights
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Consistency & Momentum",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoMiniStat(
                    label = "Current Streak",
                    value = "${consistency.currentStreakDays}d",
                    modifier = Modifier.weight(1f)
                )
                BentoMiniStat(
                    label = "Longest Streak",
                    value = "${consistency.longestStreakDays}d",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoMiniStat(
                    label = "Best Day of Week",
                    value = consistency.mostProductiveDayOfWeek ?: "—",
                    subtitle = if (consistency.mostProductiveDayCount > 0) "${consistency.mostProductiveDayCount} solved" else null,
                    modifier = Modifier.weight(1f)
                )
                BentoMiniStat(
                    label = "Best Single Day",
                    value = if (consistency.bestSingleDayCount > 0) "${consistency.bestSingleDayCount} solved" else "—",
                    subtitle = consistency.bestSingleDayDate?.format(dateFormatter),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ContestPerformanceCard(
    performance: ContestPerformanceInsights,
    accentColor: Color
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val positiveColor = if (isDark) Color(0xFF81E694) else Color(0xFF0A6E22)
    val negativeColor = if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Contest Performance",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoMiniStat(
                    label = "Best Rank",
                    value = performance.bestRank?.let { "#$it" } ?: "—",
                    subtitle = performance.bestRankContestName,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                BentoMiniStat(
                    label = "Biggest Jump",
                    value = performance.biggestPositiveJump?.let { "+$it" } ?: "—",
                    subtitle = performance.biggestJumpContestName,
                    valueColor = if (performance.biggestPositiveJump != null) positiveColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                val avg = performance.averageDelta
                val avgStr = avg?.let {
                    val sign = if (it > 0f) "+" else ""
                    "$sign${String.format(Locale.US, "%.1f", it)}"
                } ?: "—"
                val avgColor = when {
                    avg == null -> MaterialTheme.colorScheme.onSurface
                    avg > 0f -> positiveColor
                    avg < 0f -> negativeColor
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                BentoMiniStat(
                    label = "Avg Delta",
                    value = avgStr,
                    subtitle = if (performance.totalContests > 0) "${performance.totalContests} rated" else null,
                    valueColor = avgColor,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun BentoMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TagStrengthsGrowthCard(
    tagInsights: TagInsights,
    isSyncing: Boolean,
    onSyncCatalog: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tag Strengths & Growth Areas",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!tagInsights.isCatalogAvailable) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sync the Codeforces Practice catalog to analyze your strongest topics and under-practiced tags.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSyncCatalog,
                            enabled = !isSyncing,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing…", style = MaterialTheme.typography.labelMedium)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Tag Data", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else {
                // Strongest Top 3
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "STRONGEST TOPICS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (tagInsights.strongestTags.isEmpty()) {
                        Text(
                            text = "Solve tagged Codeforces problems to reveal your top strengths.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tagInsights.strongestTags.forEach { stat ->
                            TagProgressRow(
                                stat = stat,
                                maxReference = tagInsights.maxTagSolved,
                                barColor = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                    }
                }

                // Growth Areas (3 under-practiced tags)
                if (tagInsights.growthTags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "GROWTH AREAS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        tagInsights.growthTags.forEach { stat ->
                            TagProgressRow(
                                stat = stat,
                                maxReference = tagInsights.maxTagSolved,
                                barColor = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagProgressRow(
    stat: TagStat,
    maxReference: Int,
    barColor: Color,
    trackColor: Color
) {
    val denom = maxReference.coerceAtLeast(1).toFloat()
    val fraction = if (stat.solvedCount == 0) 0.04f else (stat.solvedCount.toFloat() / denom).coerceIn(0.06f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = IceMotion.defaultEffects(LocalIceMotionConfig.current),
        label = "tag_bar_${stat.tag}"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stat.tag.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${stat.solvedCount} solved",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round
        )
    }
}

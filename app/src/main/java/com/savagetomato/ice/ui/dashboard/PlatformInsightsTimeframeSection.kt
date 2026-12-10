package com.savagetomato.ice.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import java.util.Locale

@Composable
internal fun TimeframeBreakdownCard(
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

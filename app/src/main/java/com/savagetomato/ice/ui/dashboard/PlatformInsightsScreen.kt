package com.savagetomato.ice.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.ui.theme.IceTheme
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingRed

@Composable
fun PlatformInsightsRoute(
    platform: Platform,
    repository: IceRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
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
        modifier = modifier
    )
}

@Composable
fun PlatformInsightsScreen(
    uiState: PlatformInsightsUiState,
    onSelectTimeframe: (InsightsTimeframe) -> Unit,
    onSyncTagCatalog: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalIceHaptics.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val isCf = uiState.platform == Platform.CODEFORCES
    val platformTitle = if (isCf) "Codeforces Insights" else "AtCoder Insights"
    val accentColor = if (isCf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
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
                accentColor = accentColor
            )
        }

        item(key = "timeframe_breakdown") {
            TimeframeBreakdownCard(
                uiState = uiState,
                accentColor = accentColor,
                onSelectTimeframe = onSelectTimeframe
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
                        onClick = {
                            haptics.click()
                            openExternalUrl(context, uiState.profileUrl, linkOpenMode)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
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

@Preview(showBackground = true, widthDp = 412, heightDp = 860)
@Composable
private fun PlatformInsightsScreenPreview() {
    IceTheme(themeMode = ThemeMode.LIGHT) {
        PlatformInsightsScreen(
            uiState = PlatformInsightsUiState(platform = Platform.CODEFORCES),
            onSelectTimeframe = {},
            onSyncTagCatalog = {},
            onBack = {}
        )
    }
}

package com.savagetomato.ice.ui.practice.training

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.local.PracticeHistoryEntity
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.practice.components.ratingColorFor
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.RatingBlue
import com.savagetomato.ice.ui.theme.RatingCyan
import com.savagetomato.ice.ui.theme.RatingGray
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.expressivePress
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private data class WeeklyDayPoint(
    val date: LocalDate,
    val shortLabel: String,
    val count: Int,
    val avgDifficulty: Int?
)

private data class DifficultyTierSlice(
    val label: String,
    val count: Int,
    val color: Color
)

private data class TagMasteryStat(
    val tag: String,
    val count: Int
)

private data class PracticeReportMetrics(
    val totalSolved: Int,
    val currentStreakDays: Int,
    val goalCompletionPercent: Int,
    val dailyTarget: Int,
    val weeklyActivity: List<WeeklyDayPoint>,
    val difficultyTiers: List<DifficultyTierSlice>,
    val averageRating: Int?,
    val topTags: List<TagMasteryStat>,
    val revisitMasteredCount: Int,
    val dailyPracticeCount: Int
)

@Composable
fun PracticeReportRoute(
    container: AppContainer,
    repository: IceRepository,
    onBack: () -> Unit
) {
    val viewModel: PracticeTrainingViewModel = viewModel(
        factory = PracticeTrainingViewModel.Factory(container, repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeReportScreen(
        uiState = uiState,
        onBack = onBack
    )
}

@Composable
fun PracticeReportScreen(
    uiState: PracticeTrainingUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val haptics = LocalIceHaptics.current

    val metrics = remember(uiState.historyItems, uiState.queueItems, uiState.generatorPrefs.questionCount) {
        computeReportMetrics(
            history = uiState.historyItems,
            todayCompleted = uiState.queueItems.count { it.verified },
            dailyTarget = uiState.generatorPrefs.questionCount.coerceAtLeast(1)
        )
    }

    val recentHistory = remember(uiState.historyItems) {
        uiState.historyItems.take(25)
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Practice Report",
            onBack = {
                haptics.click()
                onBack()
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomBarPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero_bento_grid") {
                ReportBentoHeroGrid(metrics = metrics)
            }

            item(key = "weekly_capsule_chart") {
                WeeklyCapsuleChartCard(
                    points = metrics.weeklyActivity,
                    dailyTarget = metrics.dailyTarget
                )
            }

            item(key = "difficulty_spectrum") {
                DifficultySpectrumCard(metrics = metrics)
            }

            if (metrics.topTags.isNotEmpty()) {
                item(key = "tag_header") {
                    SettingsSectionHeader(title = "Topic Mastery")
                }

                item(key = "tag_mastery_group") {
                    val maxTagCount = metrics.topTags.maxOf { it.count }.coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        metrics.topTags.forEachIndexed { index, stat ->
                            TagMasterySegmentedRow(
                                index = index,
                                totalCount = metrics.topTags.size,
                                stat = stat,
                                maxTagCount = maxTagCount
                            )
                        }
                    }
                }
            }

            item(key = "recent_header") {
                SettingsSectionHeader(title = "Recent Verified Completions")
            }

            if (recentHistory.isEmpty()) {
                item(key = "empty_history") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "No verified practice completions yet. Solve a problem from your Practice Queue and verify it!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = recentHistory,
                    key = { _, item -> item.id }
                ) { index, item ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val shape = groupedCardShape(index = index, count = recentHistory.size)
                    val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(Platform.CODEFORCES)
                    val relativeTime = remember(item.completedAtMillis) {
                        formatRelativeTime(item.completedAtMillis)
                    }

                    Surface(
                        onClick = {
                            haptics.click()
                            openExternalUrl(context, item.url, linkOpenMode)
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePress(
                                interactionSource = interactionSource,
                                pressedScale = 0.985f
                            ),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (platform == Platform.CODEFORCES) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = if (platform == Platform.CODEFORCES) "CF" else "AC",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (platform == Platform.CODEFORCES) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (item.difficulty != null) {
                                        Text(
                                            text = item.difficulty.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = ratingColorFor(platform, item.difficulty)
                                        )
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                    Text(
                                        text = if (item.source == "REVISIT") "Revisit" else "Daily",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = relativeTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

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
}

@Composable
private fun ReportBentoHeroGrid(metrics: PracticeReportMetrics) {
    val burstPolygon = remember {
        RoundedPolygon.star(
            numVerticesPerRadius = 8,
            innerRadius = 0.74f,
            rounding = CornerRounding(0.28f),
            innerRounding = CornerRounding(0.22f)
        ).normalized()
    }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }
    val burstBg = MaterialTheme.colorScheme.tertiaryContainer
    val burstFg = MaterialTheme.colorScheme.onTertiaryContainer

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Top Feature Card (32.dp corners, primaryContainer fill)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "TOTAL PRACTICE SOLVED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Text(
                        text = metrics.totalSolved.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 54.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${metrics.dailyPracticeCount} from daily queue",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                // Sculptural 8-point burst badge for Current Practice Streak
                Box(
                    modifier = Modifier.size(94.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        androidPath.reset()
                        burstPolygon.toPath(androidPath)
                        androidPath.computeBounds(rectF, true)
                        matrix.reset()
                        val targetSize = size.minDimension * 0.96f
                        val scaleX = if (rectF.width() > 0f) targetSize / rectF.width() else 1f
                        val scaleY = if (rectF.height() > 0f) targetSize / rectF.height() else 1f
                        matrix.postTranslate(-rectF.centerX(), -rectF.centerY())
                        matrix.postScale(scaleX, scaleY)
                        matrix.postTranslate(size.width / 2f, size.height / 2f)
                        androidPath.transform(matrix)
                        drawPath(path = androidPath.asComposePath(), color = burstBg)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${metrics.currentStreakDays} Days",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = burstFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 2-Column Sub-Bento Row (24.dp corners)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Tile: Daily Goal Rate
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Daily Goal Rate",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "${metrics.goalCompletionPercent}%",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    LinearProgressIndicator(
                        progress = { (metrics.goalCompletionPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Right Tile: Revisits Mastered + Avg Rating Pill
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Revisits Mastered",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = metrics.revisitMasteredCount.toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = metrics.averageRating?.let { "Avg $it" } ?: "Avg —",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyCapsuleChartCard(
    points: List<WeeklyDayPoint>,
    dailyTarget: Int
) {
    val haptics = LocalIceHaptics.current
    val motionConfig = LocalIceMotionConfig.current
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = MaterialTheme.colorScheme.primaryContainer
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val dashedLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val maxCount = maxOf(points.maxOfOrNull { it.count } ?: 1, dailyTarget, 1)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "7-Day Activity",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any capsule to inspect • Goal: $dailyTarget/day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = selectedIdx != null,
                    enter = fadeIn(IceMotion.fastEffects(motionConfig)),
                    exit = fadeOut(IceMotion.fastEffects(motionConfig))
                ) {
                    val point = selectedIdx?.let { points.getOrNull(it) }
                    if (point != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val avgText = point.avgDifficulty?.let { " • Avg $it" } ?: ""
                            Text(
                                text = "${point.shortLabel}: ${point.count} solved$avgText",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isEmpty()) return@detectTapGestures
                            val slotWidth = size.width.toFloat() / points.size.toFloat()
                            val tapped = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                            haptics.tick()
                            selectedIdx = if (selectedIdx == tapped) null else tapped
                        }
                    }
            ) {
                if (points.isEmpty()) return@Canvas
                val slotWidth = size.width / points.size.toFloat()
                val barWidth = (slotWidth * 0.48f).coerceIn(16.dp.toPx(), 32.dp.toPx())
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                // Dashed daily goal reference line
                val goalFraction = (dailyTarget.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                val goalY = size.height * (1f - goalFraction)
                drawLine(
                    color = dashedLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                points.forEachIndexed { idx, point ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Background capsule track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner
                    )

                    if (point.count > 0) {
                        val fraction = (point.count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f)
                        val barHeight = size.height * fraction
                        val top = size.height - barHeight
                        val metGoal = point.count >= dailyTarget
                        val isSelected = selectedIdx == idx
                        drawRoundRect(
                            color = when {
                                metGoal -> primaryColor
                                isSelected -> primaryColor.copy(alpha = 0.78f)
                                else -> secondaryBarColor
                            },
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEachIndexed { idx, point ->
                    val isSelected = selectedIdx == idx
                    Text(
                        text = point.shortLabel.take(1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected || point.count >= dailyTarget) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DifficultySpectrumCard(metrics: PracticeReportMetrics) {
    val totalTiers = metrics.difficultyTiers.sumOf { it.count }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Difficulty Spectrum",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                metrics.averageRating?.let { avg ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Avg $avg",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ratingColorFor(Platform.CODEFORCES, avg),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (totalTiers == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    metrics.difficultyTiers
                        .filter { it.count > 0 }
                        .forEach { slice ->
                            Box(
                                modifier = Modifier
                                    .weight(slice.count.toFloat())
                                    .fillMaxHeight()
                                    .background(slice.color)
                            )
                        }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metrics.difficultyTiers.forEach { slice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Text(
                            text = "${slice.label} (${slice.count})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagMasterySegmentedRow(
    index: Int,
    totalCount: Int,
    stat: TagMasteryStat,
    maxTagCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = groupedCardShape(index = index, count = totalCount),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stat.tag,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stat.count} solved",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { (stat.count.toFloat() / maxTagCount.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

private fun computeReportMetrics(
    history: List<PracticeHistoryEntity>,
    todayCompleted: Int,
    dailyTarget: Int
): PracticeReportMetrics {
    val today = LocalDate.now()
    val byDate = history.groupBy { item ->
        runCatching { LocalDate.parse(item.completedDate) }.getOrNull()
    }

    val completedDateSet = byDate.keys.filterNotNull().toSet()
    var streak = 0
    var cursor = if (today in completedDateSet) today else today.minusDays(1)
    while (cursor in completedDateSet) {
        streak++
        cursor = cursor.minusDays(1)
    }

    val weekly = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val dayItems = byDate[date].orEmpty()
        val rated = dayItems.mapNotNull { it.difficulty }
        val avgDiff = if (rated.isNotEmpty()) rated.average().roundToInt() else null
        WeeklyDayPoint(
            date = date,
            shortLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            count = dayItems.size,
            avgDifficulty = avgDiff
        )
    }

    val ratings = history.mapNotNull { it.difficulty }
    val avgRating = if (ratings.isNotEmpty()) ratings.average().roundToInt() else null

    val tiers = listOf(
        DifficultyTierSlice("Beginner", ratings.count { it < 1200 }, RatingGray),
        DifficultyTierSlice("Pupil", ratings.count { it in 1200..1399 }, RatingGreen),
        DifficultyTierSlice("Specialist", ratings.count { it in 1400..1599 }, RatingCyan),
        DifficultyTierSlice("Expert+", ratings.count { it >= 1600 }, RatingBlue)
    )

    val tagCounts = HashMap<String, Int>()
    history.forEach { item ->
        item.tagsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { tag ->
                tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
            }
    }
    val topTags = tagCounts.entries
        .sortedByDescending { it.value }
        .take(6)
        .map { TagMasteryStat(tag = it.key, count = it.value) }

    val revisitCount = history.count { it.source == "REVISIT" }
    val dailyCount = history.count { it.source == "DAILY_PRACTICE" }

    val activeDaysWithCompletions = byDate.filterKeys { it != null }.size
    val goalRate = if (activeDaysWithCompletions == 0) {
        ((todayCompleted.toFloat() / dailyTarget.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        val daysMeetingGoal = byDate.entries.count { (date, items) ->
            date != null && items.size >= dailyTarget
        }
        ((daysMeetingGoal.toFloat() / activeDaysWithCompletions.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
    }

    return PracticeReportMetrics(
        totalSolved = history.size,
        currentStreakDays = streak,
        goalCompletionPercent = goalRate,
        dailyTarget = dailyTarget,
        weeklyActivity = weekly,
        difficultyTiers = tiers,
        averageRating = avgRating,
        topTags = topTags,
        revisitMasteredCount = revisitCount,
        dailyPracticeCount = dailyCount
    )
}

private fun formatRelativeTime(timestampMillis: Long): String {
    val diffSeconds = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 60L -> "Just now"
        diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
        diffSeconds < 86_400L -> "${diffSeconds / 3600L}h ago"
        else -> "${diffSeconds / 86_400L}d ago"
    }
}

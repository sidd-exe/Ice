package com.savagetomato.ice.ui.dashboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.RatingBlue
import com.savagetomato.ice.ui.theme.RatingBrown
import com.savagetomato.ice.ui.theme.RatingCyan
import com.savagetomato.ice.ui.theme.RatingGray
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingOrange
import com.savagetomato.ice.ui.theme.RatingRed
import com.savagetomato.ice.ui.theme.RatingViolet
import com.savagetomato.ice.ui.theme.RatingYellow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.floor

@Composable
fun RatingHeatmapCard(
    activityDays: List<ActivityDay>,
    solvedProblemsByDate: Map<LocalDate, List<SolvedProblem>>,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val emptyCellColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val unratedFallbackColor = MaterialTheme.colorScheme.secondary

    val weeks = remember(activityDays) { buildRatingWeekColumns(activityDays) }
    val scrollState = rememberScrollState()

    LaunchedEffect(weeks.size) {
        if (weeks.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    val ratedDaysCount = remember(activityDays, solvedProblemsByDate) {
        activityDays.count { day -> !solvedProblemsByDate[day.date].isNullOrEmpty() }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Rating Heatmap",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$ratedDaysCount days colored by peak problem difficulty",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (weeks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No solved problem data yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val cellSizeDp = 12.dp
                val cellGapDp = 3.5.dp
                val topLabelHeightDp = 18.dp
                val leftDayLabelWidthDp = 24.dp

                val density = LocalDensity.current
                val cellSizePx = with(density) { cellSizeDp.toPx() }
                val cellGapPx = with(density) { cellGapDp.toPx() }
                val topLabelHeightPx = with(density) { topLabelHeightDp.toPx() }
                val pitchPx = cellSizePx + cellGapPx

                val canvasWidthDp = remember(weeks.size) {
                    (cellSizeDp + cellGapDp) * weeks.size + 28.dp
                }
                val canvasHeightDp = topLabelHeightDp + (cellSizeDp + cellGapDp) * 7

                val textMeasurer = rememberTextMeasurer()
                val labelStyle = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val selectionStrokeColor = MaterialTheme.colorScheme.primary

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .width(leftDayLabelWidthDp)
                            .padding(top = topLabelHeightDp),
                        verticalArrangement = Arrangement.spacedBy(cellGapDp)
                    ) {
                        val dayLabels = listOf("M", "", "W", "", "F", "", "S")
                        dayLabels.forEach { label ->
                            Box(
                                modifier = Modifier.height(cellSizeDp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (label.isNotEmpty()) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(canvasWidthDp)
                                .height(canvasHeightDp)
                                .pointerInput(weeks, selectedDate) {
                                    detectTapGestures { tapOffset ->
                                        val col = floor(tapOffset.x / pitchPx).toInt()
                                        val row = floor((tapOffset.y - topLabelHeightPx) / pitchPx).toInt()
                                        if (col in weeks.indices && row in 0..6) {
                                            val tapped = weeks[col][row]
                                            if (tapped != null && !solvedProblemsByDate[tapped.date].isNullOrEmpty()) {
                                                onSelectDate(tapped.date)
                                            }
                                        }
                                    }
                                }
                        ) {
                            var lastMonth = -1
                            var lastLabelEndX = -100f
                            weeks.forEachIndexed { colIndex, column ->
                                val firstValidDay = column.firstOrNull { it != null }
                                if (firstValidDay != null) {
                                    val monthValue = firstValidDay.date.monthValue
                                    if (monthValue != lastMonth) {
                                        lastMonth = monthValue
                                        val monthName = firstValidDay.date.month.getDisplayName(
                                            TextStyle.SHORT,
                                            Locale.getDefault()
                                        )
                                        val measured = textMeasurer.measure(monthName, style = labelStyle)
                                        val x = (colIndex * pitchPx)
                                            .coerceAtMost((size.width - measured.size.width).coerceAtLeast(0f))
                                        if (x >= lastLabelEndX + 4.dp.toPx()) {
                                            drawText(
                                                textLayoutResult = measured,
                                                topLeft = Offset(x, 0f)
                                            )
                                            lastLabelEndX = x + measured.size.width
                                        }
                                    }
                                }

                                column.forEachIndexed { rowIndex, day ->
                                    if (day != null) {
                                        val dayProblems = solvedProblemsByDate[day.date].orEmpty()
                                        val cellColor = if (dayProblems.isEmpty()) {
                                            emptyCellColor
                                        } else {
                                            val peakProblem = dayProblems
                                                .filter { it.rating != null }
                                                .maxByOrNull { it.rating!! }
                                            if (peakProblem?.rating != null) {
                                                ratingHeatmapColor(peakProblem.platform, peakProblem.rating)
                                            } else {
                                                unratedFallbackColor
                                            }
                                        }
                                        val topLeft = Offset(
                                            x = colIndex * pitchPx,
                                            y = topLabelHeightPx + rowIndex * pitchPx
                                        )
                                        drawRoundRect(
                                            color = cellColor,
                                            topLeft = topLeft,
                                            size = Size(cellSizePx, cellSizePx),
                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                        )

                                        if (selectedDate != null && day.date == selectedDate) {
                                            drawRoundRect(
                                                color = selectionStrokeColor,
                                                topLeft = topLeft - Offset(1.dp.toPx(), 1.dp.toPx()),
                                                size = Size(cellSizePx + 2.dp.toPx(), cellSizePx + 2.dp.toPx()),
                                                cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                                                style = Stroke(width = 1.6.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedDate != null && !solvedProblemsByDate[selectedDate].isNullOrEmpty(),
                enter = fadeIn(IceMotion.ExpressiveSpring) +
                    expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                exit = fadeOut(IceMotion.ExpressiveSpring) +
                    shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
            ) {
                val date = selectedDate
                val problems = if (date != null) solvedProblemsByDate[date].orEmpty() else emptyList()
                if (date != null && problems.isNotEmpty()) {
                    SelectedRatingDayPanel(
                        date = date,
                        problems = problems.sortedByDescending { it.rating ?: Int.MIN_VALUE },
                        onDismiss = { onSelectDate(null) },
                        onProblemClick = { problem ->
                            openSolvedProblemUrl(context, problem.problemUrl(), linkOpenMode)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedRatingDayPanel(
    date: LocalDate,
    problems: List<SolvedProblem>,
    onDismiss: () -> Unit,
    onProblemClick: (SolvedProblem) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${date.format(formatter)} • ${problems.size} solved",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close day problems",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            problems.forEach { problem ->
                val dotColor = problem.rating?.let { ratingHeatmapColor(problem.platform, it) }
                    ?: MaterialTheme.colorScheme.secondary
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onProblemClick(problem) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = problem.problemName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (problem.rating != null) {
                            Text(
                                text = problem.rating.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = dotColor
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open problem",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun ratingHeatmapColor(platform: Platform, rating: Int): Color = when (platform) {
    Platform.CODEFORCES -> when {
        rating < 1200 -> RatingGray
        rating < 1400 -> RatingGreen
        rating < 1600 -> RatingCyan
        rating < 1900 -> RatingBlue
        rating < 2100 -> RatingViolet
        rating < 2400 -> RatingOrange
        else -> RatingRed
    }
    Platform.ATCODER -> when {
        rating < 400 -> RatingGray
        rating < 800 -> RatingBrown
        rating < 1200 -> RatingGreen
        rating < 1600 -> RatingCyan
        rating < 2000 -> RatingBlue
        rating < 2400 -> RatingYellow
        rating < 2800 -> RatingOrange
        else -> RatingRed
    }
}

private fun buildRatingWeekColumns(activityDays: List<ActivityDay>): List<List<ActivityDay?>> {
    if (activityDays.isEmpty()) return emptyList()
    val sorted = activityDays.sortedBy { it.date }
    val weeks = mutableListOf<MutableList<ActivityDay?>>()
    var currentWeek = MutableList<ActivityDay?>(7) { null }

    sorted.forEachIndexed { index, day ->
        val dayOfWeekIdx = day.date.dayOfWeek.value - 1
        if (index > 0 && dayOfWeekIdx == 0) {
            weeks.add(currentWeek)
            currentWeek = MutableList(7) { null }
        }
        currentWeek[dayOfWeekIdx] = day
    }
    weeks.add(currentWeek)
    return weeks
}

internal fun SolvedProblem.problemUrl(): String = when (platform) {
    Platform.CODEFORCES -> {
        val parts = id.removePrefix("cf_").split("_", limit = 2)
        val cid = parts.getOrNull(0).orEmpty()
        val index = parts.getOrNull(1).orEmpty()
        if (cid.isNotBlank() && index.isNotBlank()) {
            "https://codeforces.com/contest/$cid/problem/$index"
        } else {
            "https://codeforces.com/problemset"
        }
    }
    Platform.ATCODER -> {
        val rawId = id.removePrefix("ac_")
        val contestId = rawId.substringBeforeLast('_', missingDelimiterValue = "")
        if (contestId.isNotBlank() && rawId.isNotBlank()) {
            "https://atcoder.jp/contests/$contestId/tasks/$rawId"
        } else {
            "https://atcoder.jp/"
        }
    }
}

internal fun openSolvedProblemUrl(
    context: Context,
    url: String,
    linkOpenMode: LinkOpenMode = LinkOpenMode.IN_APP_TAB
) {
    openExternalUrl(context, url, linkOpenMode)
}

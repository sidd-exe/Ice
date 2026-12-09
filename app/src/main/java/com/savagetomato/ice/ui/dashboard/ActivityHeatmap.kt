package com.savagetomato.ice.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.ui.theme.IceMotion
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.floor

@Composable
fun ActivityHeatmapCard(
    activityDays: List<ActivityDay>,
    selectedDay: ActivityDay?,
    selectedDayHighestRating: Int?,
    onSelectDay: (ActivityDay?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = remember(colorScheme) {
        listOf(
            colorScheme.surfaceContainerHighest,
            colorScheme.primary.copy(alpha = 0.25f),
            colorScheme.primary.copy(alpha = 0.50f),
            colorScheme.primary.copy(alpha = 0.75f),
            colorScheme.primary
        )
    }

    val activeDaysCount = remember(activityDays) {
        activityDays.count { it.solvedCount > 0 || it.participatedInContest }
    }

    val weeks = remember(activityDays) { buildWeekColumns(activityDays) }
    val scrollState = rememberScrollState()

    LaunchedEffect(weeks.size) {
        if (weeks.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$activeDaysCount active days in the last year",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HeatmapLegend(palette = palette)
            }

            if (weeks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No activity recorded yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val cellDp = 13.dp
                val gapDp = 3.5.dp
                val monthHeaderDp = 18.dp
                val density = LocalDensity.current
                val cellPx = with(density) { cellDp.toPx() }
                val gapPx = with(density) { gapDp.toPx() }
                val stepPx = cellPx + gapPx
                val monthHeaderPx = with(density) { monthHeaderDp.toPx() }
                val cornerPx = with(density) { 3.5.dp.toPx() }
                val strokePx = with(density) { 2.dp.toPx() }

                val rightMonthClearanceDp = 28.dp
                val totalWidthDp = cellDp * weeks.size + gapDp * (weeks.size - 1).coerceAtLeast(0) + rightMonthClearanceDp
                val gridHeightDp = cellDp * 7 + gapDp * 6
                val totalHeightDp = monthHeaderDp + gridHeightDp

                val textMeasurer = rememberTextMeasurer()
                val labelStyle = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val selectionStrokeColor = MaterialTheme.colorScheme.primary
                val contestDotColor = MaterialTheme.colorScheme.tertiary

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // Fixed weekday labels
                    Column(
                        modifier = Modifier
                            .padding(top = monthHeaderDp)
                            .width(22.dp)
                            .height(gridHeightDp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayLabels = listOf("M", "", "W", "", "F", "", "S")
                        dayLabels.forEach { label ->
                            Box(
                                modifier = Modifier.height(cellDp),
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
                                .width(totalWidthDp)
                                .height(totalHeightDp)
                                .pointerInput(weeks, stepPx, monthHeaderPx) {
                                    detectTapGestures { offset ->
                                        if (offset.y < monthHeaderPx) return@detectTapGestures
                                        val col = floor(offset.x / stepPx).toInt()
                                        val row = floor((offset.y - monthHeaderPx) / stepPx).toInt()
                                        if (col in weeks.indices && row in 0 until 7) {
                                            val cellX = col * stepPx
                                            val cellY = monthHeaderPx + row * stepPx
                                            if (offset.x <= cellX + cellPx && offset.y <= cellY + cellPx) {
                                                weeks[col][row]?.let { tapped ->
                                                    onSelectDay(tapped)
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            var lastShownMonth = -1
                            var lastLabelEndX = -100f
                            weeks.forEachIndexed { colIndex, week ->
                                val firstDayInWeek = week.firstOrNull { it != null }
                                if (firstDayInWeek != null) {
                                    val monthValue = firstDayInWeek.date.monthValue
                                    if (monthValue != lastShownMonth) {
                                        lastShownMonth = monthValue
                                        val monthName = firstDayInWeek.date.month.getDisplayName(
                                            TextStyle.SHORT,
                                            Locale.getDefault()
                                        )
                                        val measured = textMeasurer.measure(monthName, style = labelStyle)
                                        val labelX = (colIndex * stepPx)
                                            .coerceAtMost((size.width - measured.size.width).coerceAtLeast(0f))
                                        if (labelX >= lastLabelEndX + 4.dp.toPx()) {
                                            drawText(
                                                textLayoutResult = measured,
                                                topLeft = Offset(labelX, 0f)
                                            )
                                            lastLabelEndX = labelX + measured.size.width
                                        }
                                    }
                                }

                                week.forEachIndexed { rowIndex, day ->
                                    if (day != null) {
                                        val x = colIndex * stepPx
                                        val y = monthHeaderPx + rowIndex * stepPx
                                        val level = intensityLevel(day.weightedScore)
                                        drawRoundRect(
                                            color = palette[level],
                                            topLeft = Offset(x, y),
                                            size = Size(cellPx, cellPx),
                                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                                        )

                                        if (day.participatedInContest && day.solvedCount == 0) {
                                            drawCircle(
                                                color = contestDotColor,
                                                radius = cellPx * 0.18f,
                                                center = Offset(x + cellPx / 2f, y + cellPx / 2f)
                                            )
                                        }

                                        if (selectedDay?.date == day.date) {
                                            drawRoundRect(
                                                color = selectionStrokeColor,
                                                topLeft = Offset(x, y),
                                                size = Size(cellPx, cellPx),
                                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                                style = Stroke(width = strokePx)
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
                visible = selectedDay != null,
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
                selectedDay?.let { day ->
                    SelectedDayBanner(
                        day = day,
                        highestRating = selectedDayHighestRating,
                        onDismiss = { onSelectDay(null) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegend(palette: List<androidx.compose.ui.graphics.Color>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Less",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        palette.forEach { color ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(color)
            )
        }
        Text(
            text = "More",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedDayBanner(
    day: ActivityDay,
    highestRating: Int?,
    onDismiss: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = day.date.format(formatter),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (day.participatedInContest) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Contest",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                val solvedText = if (day.solvedCount == 1) "1 problem solved" else "${day.solvedCount} problems solved"
                val ratingText = highestRating?.let { " • Peak $it" } ?: ""
                Text(
                    text = solvedText + ratingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close day details",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun intensityLevel(weightedScore: Float): Int = when {
    weightedScore <= 0f -> 0
    weightedScore <= 3.0f -> 1
    weightedScore <= 7.0f -> 2
    weightedScore <= 14.0f -> 3
    else -> 4
}

private fun buildWeekColumns(activityDays: List<ActivityDay>): List<List<ActivityDay?>> {
    if (activityDays.isEmpty()) return emptyList()
    val sorted = activityDays.sortedBy { it.date }
    val weeks = mutableListOf<MutableList<ActivityDay?>>()
    var currentWeek = MutableList<ActivityDay?>(7) { null }

    sorted.forEachIndexed { index, day ->
        val dayOfWeekIdx = day.date.dayOfWeek.value - 1 // Mon = 0 .. Sun = 6
        if (index > 0 && dayOfWeekIdx == 0) {
            weeks.add(currentWeek)
            currentWeek = MutableList(7) { null }
        }
        currentWeek[dayOfWeekIdx] = day
    }
    weeks.add(currentWeek)
    return weeks
}

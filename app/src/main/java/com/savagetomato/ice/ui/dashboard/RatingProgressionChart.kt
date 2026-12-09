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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingRed
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

@Composable
fun RatingProgressionCard(
    ratingHistory: List<RatingPoint>,
    selectedFilter: PlatformFilter,
    selectedPoint: RatingPoint?,
    highlightedDate: LocalDate? = null,
    onSelectPoint: (RatingPoint?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfPoints = remember(ratingHistory) {
        ratingHistory.filter { it.platform == Platform.CODEFORCES }.sortedBy { it.timestampSeconds }
    }
    val acPoints = remember(ratingHistory) {
        ratingHistory.filter { it.platform == Platform.ATCODER }.sortedBy { it.timestampSeconds }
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
                        text = "Ratings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ratingHistory.size} rated contests",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedFilter == PlatformFilter.ALL && (cfPoints.isNotEmpty() || acPoints.isNotEmpty())) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (cfPoints.isNotEmpty()) {
                            SeriesLegendDot(color = MaterialTheme.colorScheme.primary, label = "CF")
                        }
                        if (acPoints.isNotEmpty()) {
                            SeriesLegendDot(color = MaterialTheme.colorScheme.tertiary, label = "AC")
                        }
                    }
                }
            }

            if (ratingHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No rated contest history available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                RatingLineChartCanvas(
                    allPoints = ratingHistory,
                    cfPoints = cfPoints,
                    acPoints = acPoints,
                    selectedFilter = selectedFilter,
                    selectedPoint = selectedPoint,
                    highlightedDate = highlightedDate,
                    onSelectPoint = onSelectPoint
                )
            }

            AnimatedVisibility(
                visible = selectedPoint != null,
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
                selectedPoint?.let { point ->
                    SelectedRatingBanner(
                        point = point,
                        onDismiss = { onSelectPoint(null) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingLineChartCanvas(
    allPoints: List<RatingPoint>,
    cfPoints: List<RatingPoint>,
    acPoints: List<RatingPoint>,
    selectedFilter: PlatformFilter,
    selectedPoint: RatingPoint?,
    highlightedDate: LocalDate?,
    onSelectPoint: (RatingPoint?) -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val crosshairColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val cfSeriesColor = MaterialTheme.colorScheme.primary
    val acSeriesColor = MaterialTheme.colorScheme.tertiary
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bandAlpha = if (isDark) 0.13f else 0.16f

    val minRatingRaw = allPoints.minOf { it.newRating }
    val maxRatingRaw = allPoints.maxOf { it.newRating }
    val minY = (floor((minRatingRaw - 150) / 200.0) * 200.0).toFloat().coerceAtLeast(0f)
    val maxY = (ceil((maxRatingRaw + 150) / 200.0) * 200.0).toFloat().coerceAtLeast(minY + 400f)

    val tierBands = remember(selectedFilter) {
        if (selectedFilter == PlatformFilter.CODEFORCES) {
            listOf(
                Triple(0f, 1200f, Color(0xFFCCCCCC)),
                Triple(1200f, 1400f, Color(0xFF77FF77)),
                Triple(1400f, 1600f, Color(0xFF77DDBB)),
                Triple(1600f, 1900f, Color(0xFFAAAAFF)),
                Triple(1900f, 2100f, Color(0xFFFF88FF)),
                Triple(2100f, 2300f, Color(0xFFFFCC88)),
                Triple(2300f, 2400f, Color(0xFFFFBB55)),
                Triple(2400f, 2600f, Color(0xFFFF7777)),
                Triple(2600f, 3000f, Color(0xFFFF3333)),
                Triple(3000f, 5000f, Color(0xFFAA0000))
            )
        } else {
            listOf(
                Triple(0f, 400f, Color(0xFF808080)),
                Triple(400f, 800f, Color(0xFF804000)),
                Triple(800f, 1200f, Color(0xFF008000)),
                Triple(1200f, 1600f, Color(0xFF00C0C0)),
                Triple(1600f, 2000f, Color(0xFF0000FF)),
                Triple(2000f, 2400f, Color(0xFFC0C000)),
                Triple(2400f, 2800f, Color(0xFFFF8000)),
                Triple(2800f, 5000f, Color(0xFFFF0000))
            )
        }
    }

    val yTicks = remember(selectedFilter, minY, maxY) {
        val boundaries = if (selectedFilter == PlatformFilter.CODEFORCES) {
            listOf(1200, 1400, 1600, 1900, 2100, 2300, 2400, 2600, 3000, 3500)
        } else {
            listOf(400, 800, 1200, 1600, 2000, 2400, 2800, 3200, 3600)
        }
        val visible = boundaries.filter { it >= minY && it <= maxY }.toMutableList()
        if (visible.size < 2) {
            val step = ((maxY - minY) / 4f).coerceAtLeast(100f)
            (0..4).map { (minY + step * it).toInt() }
        } else {
            visible
        }
    }

    val minTime = allPoints.minOf { it.timestampSeconds }
    val maxTime = allPoints.maxOf { it.timestampSeconds }
    val timeSpan = (maxTime - minTime).coerceAtLeast(1L)

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM yy") }
    val zone = remember { ZoneId.systemDefault() }

    var plottedPoints by remember { mutableStateOf<List<Pair<RatingPoint, Offset>>>(emptyList()) }

    fun findNearest(tapOffset: Offset): RatingPoint? {
        return plottedPoints.minByOrNull { (_, pos) ->
            hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
        }?.first
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .pointerInput(allPoints) {
                detectTapGestures { offset ->
                    onSelectPoint(findNearest(offset))
                }
            }
    ) {
        val leftPad = 42.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 10.dp.toPx()
        val bottomPad = 24.dp.toPx()

        val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        fun mapX(timestamp: Long): Float {
            if (maxTime == minTime) return leftPad + chartWidth / 2f
            val fraction = (timestamp - minTime).toFloat() / timeSpan.toFloat()
            return leftPad + fraction * chartWidth
        }

        fun mapY(rating: Int): Float {
            val fraction = (rating - minY) / (maxY - minY)
            return topPad + chartHeight * (1f - fraction.coerceIn(0f, 1f))
        }

        tierBands.forEach { (bandMin, bandMax, bandColor) ->
            val clampedLow = bandMin.coerceIn(minY, maxY)
            val clampedHigh = bandMax.coerceIn(minY, maxY)
            if (clampedHigh > clampedLow) {
                val topY = mapY(clampedHigh.toInt())
                val bottomY = mapY(clampedLow.toInt())
                drawRect(
                    color = bandColor.copy(alpha = bandAlpha),
                    topLeft = Offset(leftPad, topY),
                    size = Size(chartWidth, bottomY - topY)
                )
            }
        }

        yTicks.forEach { tickValue ->
            val y = mapY(tickValue)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(leftPad + chartWidth, y),
                strokeWidth = 1.dp.toPx()
            )
            val labelText = tickValue.toString()
            val measured = textMeasurer.measure(labelText, style = axisLabelStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = y - measured.size.height / 2f
                )
            )
        }

        val startDateText = Instant.ofEpochSecond(minTime).atZone(zone).format(dateFormatter)
        val endDateText = Instant.ofEpochSecond(maxTime).atZone(zone).format(dateFormatter)
        val startMeasured = textMeasurer.measure(startDateText, style = axisLabelStyle)
        val endMeasured = textMeasurer.measure(endDateText, style = axisLabelStyle)
        val labelY = topPad + chartHeight + 6.dp.toPx()

        drawText(
            textLayoutResult = startMeasured,
            topLeft = Offset(leftPad, labelY)
        )
        if (maxTime > minTime) {
            drawText(
                textLayoutResult = endMeasured,
                topLeft = Offset(leftPad + chartWidth - endMeasured.size.width, labelY)
            )
        }

        val collectedCoords = mutableListOf<Pair<RatingPoint, Offset>>()

        fun drawSeries(points: List<RatingPoint>, color: Color) {
            if (points.isEmpty()) return
            val offsets = points.map { pt ->
                val pos = Offset(mapX(pt.timestampSeconds), mapY(pt.newRating))
                collectedCoords.add(pt to pos)
                pos
            }

            if (offsets.size > 1) {
                val baselineY = topPad + chartHeight
                val areaPath = Path().apply {
                    moveTo(offsets.first().x, baselineY)
                    offsets.forEach { pt -> lineTo(pt.x, pt.y) }
                    lineTo(offsets.last().x, baselineY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = if (isDark) 0.24f else 0.18f),
                            Color.Transparent
                        ),
                        startY = topPad,
                        endY = baselineY
                    )
                )

                val path = Path().apply {
                    moveTo(offsets.first().x, offsets.first().y)
                    for (idx in 1 until offsets.size) {
                        lineTo(offsets[idx].x, offsets[idx].y)
                    }
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val dotRadius = if (offsets.size > 35) 2.5.dp.toPx() else 3.5.dp.toPx()
            offsets.forEachIndexed { idx, pos ->
                val point = points[idx]
                val isSelected = point == selectedPoint
                val isLatest = idx == offsets.lastIndex
                if (isSelected) {
                    drawLine(
                        color = crosshairColor,
                        start = Offset(pos.x, topPad),
                        end = Offset(pos.x, topPad + chartHeight),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                    drawCircle(
                        color = color.copy(alpha = 0.22f),
                        radius = 10.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 5.5.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx(),
                        center = pos
                    )
                } else {
                    if (isLatest) {
                        drawCircle(
                            color = color.copy(alpha = 0.22f),
                            radius = 8.dp.toPx(),
                            center = pos
                        )
                    }
                    drawCircle(
                        color = color,
                        radius = dotRadius,
                        center = pos
                    )
                }
            }
        }

        drawSeries(cfPoints, cfSeriesColor)
        drawSeries(acPoints, acSeriesColor)

        if (highlightedDate != null) {
            val matchingPoints = allPoints.filter { pt ->
                Instant.ofEpochSecond(pt.timestampSeconds).atZone(zone).toLocalDate() == highlightedDate
            }
            val markerX = if (matchingPoints.isNotEmpty()) {
                mapX(matchingPoints.first().timestampSeconds)
            } else {
                val epochSec = highlightedDate.atStartOfDay(zone).toEpochSecond()
                if (epochSec in minTime..maxTime) mapX(epochSec) else null
            }

            if (markerX != null) {
                drawLine(
                    color = cfSeriesColor,
                    start = Offset(markerX, topPad),
                    end = Offset(markerX, topPad + chartHeight),
                    strokeWidth = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                )
                matchingPoints.forEach { pt ->
                    val ptPos = Offset(mapX(pt.timestampSeconds), mapY(pt.newRating))
                    drawCircle(
                        color = cfSeriesColor.copy(alpha = 0.28f),
                        radius = 11.dp.toPx(),
                        center = ptPos
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 6.dp.toPx(),
                        center = ptPos
                    )
                    drawCircle(
                        color = cfSeriesColor,
                        radius = 4.2.dp.toPx(),
                        center = ptPos
                    )
                }
            }
        }

        plottedPoints = collectedCoords
    }
}

@Composable
private fun SeriesLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedRatingBanner(
    point: RatingPoint,
    onDismiss: () -> Unit
) {
    val delta = point.newRating - point.oldRating
    val deltaText = when {
        delta > 0 -> "+$delta"
        else -> delta.toString()
    }
    val deltaColor = when {
        delta > 0 -> RatingGreen
        delta < 0 -> RatingRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val platformColor = if (point.platform == Platform.CODEFORCES) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
    val dateText = remember(point.timestampSeconds) {
        Instant.ofEpochSecond(point.timestampSeconds)
            .atZone(ZoneId.systemDefault())
            .format(dateFormatter)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(platformColor)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = point.contestName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateText • Rank #${point.rank}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = point.newRating.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = deltaColor
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close contest details",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

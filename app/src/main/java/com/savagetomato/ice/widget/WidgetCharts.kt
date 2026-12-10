package com.savagetomato.ice.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import com.savagetomato.ice.ui.dashboard.intensityLevel
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.RatingPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun bitmap(context: Context, width: Float, height: Int, draw: Canvas.(Float, Paint) -> Unit): Bitmap {
    val w = width.coerceIn(4f, 560f)
    val density = context.resources.displayMetrics.density.coerceAtMost(2f)
    return createBitmap((w * density).toInt(), (height * density).toInt(),
        Bitmap.Config.ARGB_8888).also {
        Canvas(it).apply {
            scale(density, density)
            draw(w, Paint(Paint.ANTI_ALIAS_FLAG))
        }
    }
}

internal fun heatmapDays(kind: WidgetKind, data: DashboardData): Map<LocalDate, Int> {
    val today = LocalDate.now()
    val year = today.minusDays(364)..today
    if (kind == WidgetKind.ACTIVITY) {
        return data.activityDays.filter { it.date in year && (it.solvedCount > 0 || it.participatedInContest) }
            .associate { it.date to intensityLevel(it.weightedScore) }
    }
    return buildMap {
        for (problem in data.solvedProblems) {
            val rating = problem.rating ?: continue
            val date = Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(ZoneId.systemDefault()).toLocalDate()
            if (date in year) put(date, maxOf(rating, get(date) ?: rating))
        }
    }
}

internal fun activityColors(scheme: ColorScheme) = listOf(
    scheme.surfaceContainerHighest,
    scheme.primary.copy(alpha = 0.25f),
    scheme.primary.copy(alpha = 0.50f),
    scheme.primary.copy(alpha = 0.75f),
    scheme.primary
)

internal fun heatmapBitmap(
    context: Context, width: Float, height: Int, days: Map<LocalDate, Int>, kind: WidgetKind, scheme: ColorScheme
) =
    bitmap(context, width, height) { w, paint ->
        val today = LocalDate.now()
        val labelWidth = 16f
        val labelHeight = 12f
        val pitch = ((height - labelHeight) / 7).coerceIn(4f, 13f)
        val columns = ((w - labelWidth) / pitch).toInt().coerceIn(1, 53)
        val cellSize = (pitch - 1.6f).coerceAtLeast(1f)
        val gridWidth = columns * pitch
        val gridLeft = labelWidth + ((w - labelWidth - gridWidth) / 2).coerceAtLeast(0f)
        val gridTop = labelHeight + ((height - labelHeight - pitch * 7) / 2).coerceAtLeast(0f)
        val monthFormat = DateTimeFormatter.ofPattern("MMM")
        val palette = activityColors(scheme).map { it.toArgb() }
        val start = today.minusDays(today.dayOfWeek.value.toLong() - 1).minusWeeks(columns.toLong() - 1)
        paint.textSize = 8f
        paint.color = scheme.onSurfaceVariant.toArgb()
        listOf(0 to "M", 2 to "W", 4 to "F", 6 to "S").forEach { (row, label) ->
            val baseline = gridTop + row * pitch + (cellSize - paint.ascent() - paint.descent()) / 2
            drawText(label, gridLeft - 5f - paint.measureText(label), baseline, paint)
        }
        var lastLabelRight = Float.NEGATIVE_INFINITY
        for (column in 0 until columns) {
            val monday = start.plusWeeks(column.toLong())
            val x = gridLeft + column * pitch
            if (column == 0 || monday.month != monday.minusWeeks(1).month) {
                val label = monday.format(monthFormat)
                val right = x + paint.measureText(label)
                if (x >= lastLabelRight + 5 && right <= w) {
                    paint.color = scheme.onSurfaceVariant.toArgb()
                    drawText(label, x, gridTop - 3f, paint)
                    lastLabelRight = right
                }
            }
            for (row in 0..6) {
                val date = monday.plusDays(row.toLong())
                if (date > today) continue
                val value = days[date]
                paint.color = when {
                    value == null -> palette[0]
                    kind == WidgetKind.ACTIVITY -> palette[value]
                    value >= 2400 -> 0xffdc665c.toInt()
                    value >= 1900 -> 0xffa579cf.toInt()
                    value >= 1500 -> 0xff488bcb.toInt()
                    value >= 1200 -> 0xff44a285.toInt()
                    else -> 0xff84909c.toInt()
                }
                val y = gridTop + row * pitch
                drawRoundRect(x, y, x + cellSize, y + cellSize, 1.5f, 1.5f, paint)
            }
        }
    }

internal fun ratingBitmap(context: Context, width: Float, height: Int, points: List<RatingPoint>, axes: Boolean, scheme: ColorScheme) =
    bitmap(context, width, height) { w, paint ->
        val first = points.minOf { it.timestampSeconds }
        val last = points.maxOf { it.timestampSeconds }
        val minimum = points.minOf { it.newRating } - 50
        val maximum = points.maxOf { it.newRating } + 50
        val left = if (axes) 30f else 3f
        val bottom = height - if (axes) 14f else 3f
        fun y(rating: Int) = bottom - (rating - minimum).toFloat() / (maximum - minimum) * (bottom - 5)
        if (axes) {
            paint.textSize = 8f
            for (rating in (minimum / 200 * 200)..maximum step 200) {
                if (rating < minimum) continue
                paint.color = if (rating % 400 == 0) 0x306989a4 else 0x205da992
                drawRect(left, y((rating + 200).coerceAtMost(maximum)), w, y(rating), paint)
                paint.color = scheme.onSurfaceVariant.toArgb()
                drawText(rating.toString(), 0f, y(rating), paint)
            }
            val formatter = DateTimeFormatter.ofPattern("MMM yy").withZone(ZoneId.systemDefault())
            val startLabel = formatter.format(Instant.ofEpochSecond(first))
            drawText(startLabel, left, height - 2f, paint)
            val endLabel = formatter.format(Instant.ofEpochSecond(last))
            if (endLabel != startLabel && left + paint.measureText(startLabel) + 8 < w - paint.measureText(endLabel)) {
                drawText(endLabel, w - paint.measureText(endLabel), height - 2f, paint)
            }
        }
        for ((platform, series) in points.groupBy { it.platform }) {
            paint.color = if (platform == Platform.CODEFORCES) scheme.primary.toArgb() else scheme.tertiary.toArgb()
            paint.strokeWidth = 2f
            val coordinates = series.sortedBy { it.timestampSeconds }.map { point ->
                val fraction = if (last == first) 0.5f else (point.timestampSeconds - first).toFloat() / (last - first)
                val x = left + fraction * (w - left - 5)
                x to y(point.newRating)
            }
            if (!axes && coordinates.size > 1) {
                val fill = Path().apply {
                    moveTo(coordinates.first().first, bottom)
                    coordinates.forEach { (x, y) -> lineTo(x, y) }
                    lineTo(coordinates.last().first, bottom)
                    close()
                }
                val translucent = (paint.color and 0x00ffffff) or 0x55000000
                paint.shader = LinearGradient(0f, 0f, 0f, bottom, translucent, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                drawPath(fill, paint)
                paint.shader = null
            }
            var previous: Pair<Float, Float>? = null
            for ((x, y) in coordinates) {
                previous?.let { drawLine(it.first, it.second, x, y, paint) }
                drawCircle(x, y, 1.8f, paint)
                previous = x to y
            }
            previous?.let { drawCircle(it.first, it.second, 3.5f, paint) }
        }
    }
internal fun medallionBitmap(context: Context, kind: WidgetKind, size: Int, color: Int): Bitmap =
    bitmap(context, size.toFloat(), size) { width, paint ->
        val lobes = when (kind) {
            WidgetKind.ACTIVITY -> 8
            WidgetKind.RATINGS -> 4
            else -> 6
        }
        val center = width / 2
        val silhouette = Path()
        for (step in 0 until 144) {
            val angle = step * (2 * Math.PI / 144)
            val radius = center * (0.87 + 0.11 * kotlin.math.cos(lobes * angle))
            val x = center + (radius * kotlin.math.cos(angle)).toFloat()
            val y = center + (radius * kotlin.math.sin(angle)).toFloat()
            if (step == 0) silhouette.moveTo(x, y) else silhouette.lineTo(x, y)
        }
        silhouette.close()
        paint.color = color
        drawPath(silhouette, paint)
    }
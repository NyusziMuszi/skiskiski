package com.eszter.skiskiski.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.logic.Point
import com.eszter.skiskiski.logic.formatNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private val axisDate = DateTimeFormatter.ofPattern("d MMM yy", Locale.UK)

/** Round gridline values covering [low]..[high], about three steps apart. */
private fun ticks(low: Double, high: Double): List<Double> {
    val span = (high - low).takeIf { it > 0 } ?: maxOf(abs(high) * 0.2, 2.0)
    val rough = span / 3
    val power = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * power }.first { it >= rough }
    var bottom = floor(low / step) * step
    var top = ceil(high / step) * step
    if (top == bottom) {
        bottom -= step
        top += step
    }
    val count = Math.round((top - bottom) / step).toInt()
    return (0..count).map { bottom + it * step }
}

private fun DrawScope.line(points: List<Offset>, colour: Color) {
    val path = Path()
    points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
    drawPath(path, colour, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Dots under the line, darkest where the line is highest and gone by [bottom]. */
private fun DrawScope.area(points: List<Offset>, bottom: Float, colour: Color) {
    if (points.size < 2) return
    val path = Path()
    path.moveTo(points.first().x, bottom)
    points.forEach { path.lineTo(it.x, it.y) }
    path.lineTo(points.last().x, bottom)
    path.close()
    val shades = listOf(colour.copy(alpha = 0.55f), colour.copy(alpha = 0.05f))
    val fading = Brush.verticalGradient(shades, startY = points.minOf { it.y }, endY = bottom)
    clipPath(path) { dotGrid(fading, dotPitchPx(), dotPitchPx() * DOT) }
}

/** The small line beside an exercise in the Progress list. */
@Composable
fun Sparkline(points: List<Point>, modifier: Modifier = Modifier) {
    val colour = LocalExtraColors.current.series
    Canvas(modifier) {
        if (points.isEmpty()) return@Canvas
        val pad = 4.dp.toPx()
        val low = points.minOf { it.value }
        val span = (points.maxOf { it.value } - low).takeIf { it > 0 }
        val first = points.first().day
        val days = (points.last().day - first).coerceAtLeast(1)
        val offsets = points.map {
            Offset(
                pad + (size.width - 2 * pad) * (it.day - first) / days,
                if (span == null) size.height / 2
                else size.height - pad - (size.height - 2 * pad) * ((it.value - low) / span).toFloat(),
            )
        }
        area(offsets, size.height, colour)
        line(offsets, colour)
        drawCircle(colour, 4.dp.toPx(), offsets.last())
    }
}

/**
 * Values over time. Tap or drag to pick a visit; the screen shows its value above the chart.
 * [points] must be in date order.
 */
@Composable
fun TrendChart(
    points: List<Point>,
    selected: Int,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colours = LocalExtraColors.current
    val page = MaterialTheme.colorScheme.background
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val left = with(density) { 40.dp.toPx() }
    val right = with(density) { 8.dp.toPx() }

    val first = points.first().day
    val days = (points.last().day - first).coerceAtLeast(1)

    fun x(day: Long, width: Float): Float =
        if (points.size == 1) (left + width - right) / 2
        else left + (width - left - right) * (day - first) / days

    fun nearest(at: Float, width: Float): Int =
        points.indices.minBy { abs(x(points[it].day, width) - at) }

    Canvas(
        modifier.fillMaxWidth().height(240.dp)
            .semantics { contentDescription = description }
            .pointerInput(points) {
                detectTapGestures { onSelect(nearest(it.x, size.width.toFloat())) }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures { change, _ ->
                    onSelect(nearest(change.position.x, size.width.toFloat()))
                }
            },
    ) {
        val top = 8.dp.toPx()
        val bottom = size.height - 24.dp.toPx()
        val ticks = ticks(points.minOf { it.value }, points.maxOf { it.value })
        val low = ticks.first()
        val span = ticks.last() - low
        fun y(value: Double) = bottom - (bottom - top) * ((value - low) / span).toFloat()

        // Dashed, so the solid line marking the picked visit stands out.
        val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        ticks.forEach { tick ->
            val at = y(tick)
            drawLine(
                if (tick == low) colours.axis else colours.grid,
                Offset(left, at),
                Offset(size.width - right, at),
                1.dp.toPx(),
                pathEffect = if (tick == low) null else dashes,
            )
            val label = measurer.measure(formatNumber(tick), labelStyle)
            drawText(label, topLeft = Offset(left - 8.dp.toPx() - label.size.width, at - label.size.height / 2))
        }

        val dates = if (points.size == 1) listOf(points[0].day) else listOf(first, points.last().day)
        dates.forEachIndexed { i, day ->
            val label = measurer.measure(LocalDate.ofEpochDay(day).format(axisDate), labelStyle)
            val at = when {
                dates.size == 1 -> x(day, size.width) - label.size.width / 2
                i == 0 -> left
                else -> size.width - right - label.size.width
            }
            drawText(label, topLeft = Offset(at, bottom + 6.dp.toPx()))
        }

        val offsets = points.map { Offset(x(it.day, size.width), y(it.value)) }
        area(offsets, bottom, colours.series)
        val picked = offsets.getOrNull(selected)
        if (picked != null) {
            drawLine(colours.axis, Offset(picked.x, top), Offset(picked.x, bottom), 1.dp.toPx())
        }
        line(offsets, colours.series)

        // A hollow dot for every visit until they would run together. The picked one is solid.
        offsets.forEachIndexed { i, p ->
            if (i == selected) {
                drawCircle(page, 8.dp.toPx(), p)
                drawCircle(colours.series, 6.dp.toPx(), p)
            } else if (points.size <= 30) {
                drawCircle(page, 5.dp.toPx(), p)
                drawCircle(colours.series, 4.dp.toPx(), p, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

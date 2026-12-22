package com.eszter.skiskiski.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI

/** Diagonal lines over the whole drawing area. Clip first: they overshoot its edges. */
private fun DrawScope.stripes(colour: Color, gap: Dp, width: Dp) {
    var x = -size.height
    while (x < size.width) {
        drawLine(colour, Offset(x, size.height), Offset(x + size.height, 0f), width.toPx())
        x += gap.toPx()
    }
}

/** Bold stripes: the trip day. */
fun DrawScope.boldStripes(colour: Color) = stripes(colour, gap = 5.dp, width = 2.dp)

/** Faint enough for text to sit on: ticked sets. */
fun DrawScope.faintStripes(colour: Color) = stripes(colour.copy(alpha = 0.1f), gap = 9.dp, width = 3.dp)

fun Modifier.boldStripes(colour: Color) = drawBehind { boldStripes(colour) }

fun Modifier.faintStripes(colour: Color) = drawBehind { faintStripes(colour) }

/** A dashed circle, for warm-up sets. */
fun Modifier.dashedRing(colour: Color) = drawBehind {
    val width = 2.dp.toPx()
    val radius = (size.minDimension - width) / 2
    // Ten dashes and ten gaps of equal length, so there is no seam where the circle closes.
    val dash = (2 * PI.toFloat() * radius) / 20
    drawCircle(
        colour,
        radius,
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

/** The outline that makes a card its own block. */
fun Modifier.cardOutline(brush: Brush) = drawWithContent {
    drawContent()
    val width = 1.5.dp.toPx()
    drawRoundRect(
        brush,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        // Matches Material's card corners.
        cornerRadius = CornerRadius(12.dp.toPx() - width / 2),
        style = Stroke(width),
    )
}

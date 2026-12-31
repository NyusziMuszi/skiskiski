package com.eszter.skiskiski.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** The segments lit for 0 to 9. a is the top one, b to f carry on clockwise, and g is the middle. */
private val litSegments =
    listOf("abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg")

// All as shares of a digit's height.
private const val WIDTH = 0.55f
private const val THICKNESS = 0.12f
private const val SPACING = WIDTH + THICKNESS * 2
/** How far the top leans to the right. */
private const val SLANT = 0.11f
/** What the last digit takes up, with its lean and its decimal point. */
private const val LAST = 0.74f

/** A whole number on a seven-segment display, the segments and decimal points not in use showing faintly. */
@Composable
fun SegmentNumber(number: String, lit: Color, unlit: Color, modifier: Modifier = Modifier) {
    val height = dotSpan(21)
    val width = height * ((number.length - 1) * SPACING + LAST)
    Canvas(modifier.size(width, height).semantics { contentDescription = number }) {
        val high = size.height
        val half = high * THICKNESS / 2
        val left = half
        val right = high * WIDTH - half
        val top = half
        val middle = high / 2
        val bottom = high - half
        // a to g, each as the two ends of the line down its middle.
        val segments = listOf(
            Offset(left, top) to Offset(right, top),
            Offset(right, top) to Offset(right, middle),
            Offset(right, middle) to Offset(right, bottom),
            Offset(left, bottom) to Offset(right, bottom),
            Offset(left, middle) to Offset(left, bottom),
            Offset(left, top) to Offset(left, middle),
            Offset(left, middle) to Offset(right, middle),
        )
        number.forEachIndexed { place, digit ->
            fun slanted(point: Offset) =
                Offset(place * high * SPACING + point.x + (high - point.y) * SLANT, point.y)
            segments.forEachIndexed { i, (from, to) ->
                val along = (to - from) / (to - from).getDistance()
                val across = Offset(-along.y, along.x)
                // Pulled in from the ends, to leave a gap where segments meet.
                val first = from + along * (half * 0.2f)
                val last = to - along * (half * 0.2f)
                // A bar with a point at each end.
                val corners = listOf(
                    first,
                    first + (along + across) * half,
                    last + (across - along) * half,
                    last,
                    last - (along + across) * half,
                    first + (along - across) * half,
                ).map(::slanted)
                val bar = Path().apply {
                    moveTo(corners.first().x, corners.first().y)
                    corners.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(bar, if ('a' + i in litSegments[digit.digitToInt()]) lit else unlit)
            }
            // The decimal point, never lit for a whole number.
            drawCircle(unlit, half * 1.1f, slanted(Offset(right + half * 3, bottom)))
        }
    }
}

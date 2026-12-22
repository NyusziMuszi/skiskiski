package com.eszter.skiskiski.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/** Half the base over the height, so that every peak has the same angle: 50 wide by 36 tall. */
const val PEAK_SLOPE = 25f / 36f

/** A mountain with its summit at [summit] and a flat base along [baseY]. */
fun mountainPath(summit: Offset, baseY: Float, halfBase: Float) = Path().apply {
    moveTo(summit.x, summit.y)
    lineTo(summit.x + halfBase, baseY)
    lineTo(summit.x - halfBase, baseY)
    close()
}

/**
 * A solid peak with snow on it: something done. The snow stops [rim] short of the edges, or it
 * would run into a pale page and the mountain would look cut off.
 */
fun DrawScope.snowPeak(summit: Offset, baseY: Float, halfBase: Float, rock: Brush, snow: Color, rim: Float = 1.5.dp.toPx()) {
    drawPath(mountainPath(summit, baseY, halfBase), rock)

    val height = baseY - summit.y
    // How far a side moves out for each step down.
    val spread = halfBase / height
    val top = summit.y + rim * hypot(halfBase, height) / halfBase
    val bottom = summit.y + height * 0.44f
    val half = (bottom - top) * spread
    val tooth = (bottom - top) * 0.22f
    val cap = Path().apply {
        moveTo(summit.x, top)
        lineTo(summit.x + half, bottom)
        // A jagged lower edge, as snow lies in the gullies.
        lineTo(summit.x + half * 0.4f, bottom - tooth)
        lineTo(summit.x, bottom)
        lineTo(summit.x - half * 0.45f, bottom - tooth)
        lineTo(summit.x - half, bottom)
        close()
    }
    drawPath(cap, snow)
}

/** A small flag on a pole standing on [foot], 10dp tall. */
fun DrawScope.summitFlag(foot: Offset, colour: Color) {
    val height = 10.dp.toPx()
    drawLine(colour, foot, Offset(foot.x, foot.y - height), 1.5.dp.toPx())
    val pennant = Path().apply {
        moveTo(foot.x, foot.y - height)
        lineTo(foot.x + 7.dp.toPx(), foot.y - height * 0.75f)
        lineTo(foot.x, foot.y - height * 0.5f)
        close()
    }
    drawPath(pennant, colour)
}

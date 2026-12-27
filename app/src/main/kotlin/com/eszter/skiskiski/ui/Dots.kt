package com.eszter.skiskiski.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.logic.DotPattern
import com.eszter.skiskiski.logic.outline
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The space between the centres of neighbouring dots, the same everywhere: titles, icons, circles and
 * snow. [DotFont]'s dots are a tenth of its text size apart, so titles are 25dp.
 */
val DotPitch = 2.5.dp

/** How wide a dot is, as a share of the space it has. The same as in [DotFont]. */
const val DOT = 0.9f

/** [DotPitch] in whole screen pixels, so that rows of dots are evenly spaced. */
fun Density.dotPitchPx(): Float = DotPitch.roundToPx().toFloat()

/** How much room [count] dots take. */
@Composable
fun dotSpan(count: Int): Dp = with(LocalDensity.current) { (dotPitchPx() * count).toDp() }

/**
 * Nudges something by less than a dot, onto the one grid that covers the whole screen. Put it straight
 * before the thing's own size. For writing in [DotFont] set [text], which goes by the line it stands on.
 */
fun Modifier.onMatrix(text: Boolean = false) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val pitch = dotPitchPx()
    fun nudge(at: Float) = ((at / pitch).roundToInt() * pitch - at).roundToInt()
    layout(placeable.width, placeable.height) {
        val at = coordinates?.positionInRoot() ?: Offset.Zero
        val baseline = if (text) placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: 0 else 0
        placeable.place(nudge(at.x), nudge(at.y + baseline))
    }
}

/**
 * Puts something on the grid and makes it a whole number of dots wide and high, so that [dotOutline]
 * comes out even. It goes up to the next dot if there is room, and otherwise down.
 */
fun Modifier.wholeDots() = layout { measurable, constraints ->
    val pitch = dotPitchPx().toInt()
    fun whole(wanted: Int, max: Int): Int {
        val up = (wanted + pitch - 1) / pitch * pitch
        return if (up <= max) up else max / pitch * pitch
    }
    val width = whole(
        if (constraints.hasFixedWidth) constraints.maxWidth
        else constraints.constrainWidth(measurable.maxIntrinsicWidth(constraints.maxHeight)),
        constraints.maxWidth,
    )
    val height = whole(
        if (constraints.hasFixedHeight) constraints.maxHeight
        else constraints.constrainHeight(measurable.maxIntrinsicHeight(width)),
        constraints.maxHeight,
    )
    val placeable = measurable.measure(Constraints.fixed(width, height))
    // Rounded down, it is smaller than the space it has to fill, so it goes in the middle of that.
    val outerWidth = constraints.constrainWidth(width)
    val outerHeight = constraints.constrainHeight(height)
    layout(outerWidth, outerHeight) {
        val at = coordinates?.positionInRoot() ?: Offset.Zero
        fun place(at: Float, spare: Int) = (((at + spare / 2f) / pitch).roundToInt() * pitch - at).roundToInt()
        placeable.place(place(at.x, outerWidth - width), place(at.y, outerHeight - height))
    }
}

/** How [dotOutline] fills what it goes round. */
enum class DotFill {
    /** Up to the dots, for boxes. */
    WHOLE,

    /** Leaving a gap of one dot, so that solid buttons still show the dots around them. */
    INSET,
}

/**
 * An outline of dots along the edge, one dot thick. Buttons are pills and fields are square-cornered,
 * which tells them apart. A card that isn't a pill rounds its corners by [rounding] dots. Put it after
 * [wholeDots].
 */
fun Modifier.dotOutline(
    dots: Brush,
    pill: Boolean,
    fill: Brush? = null,
    how: DotFill = DotFill.WHOLE,
    rounding: Float = 0f,
) =
    drawWithCache {
        val pitch = dotPitchPx()
        val columns = (size.width / pitch).roundToInt()
        val rows = (size.height / pitch).roundToInt()
        val centres = centres(if (pill) outline(columns, rows) else outline(columns, rows, corner = rounding), pitch)
        val inset = pitch * if (how == DotFill.INSET) 2f else 0.5f
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        val corner = if (pill) CornerRadius(inner.minDimension / 2) else CornerRadius.Zero
        onDrawWithContent {
            if (fill != null) drawRoundRect(fill, Offset(inset, inset), inner, corner)
            drawContent()
            dots(dots, centres, pitch * DOT)
        }
    }

/** How round the corners of cards and other blocks are. Buttons are pills and fields are square. */
val AppCornerRadius = 8.dp

/** Smooth, like the casing round a display. Buttons, fields and the countdown card are outlined in dots. */
val AppCorner = RoundedCornerShape(AppCornerRadius)

/** A round dot at each of [centres], all drawn at once. */
fun DrawScope.dots(brush: Brush, centres: List<Offset>, diameter: Float) {
    val points = FloatArray(centres.size * 2)
    centres.forEachIndexed { i, centre ->
        points[i * 2] = centre.x
        points[i * 2 + 1] = centre.y
    }
    val paint = Paint()
    brush.applyTo(size, paint, 1f)
    paint.strokeWidth = diameter
    paint.strokeCap = StrokeCap.Round
    // Android's own call, as Compose's drawPoints draws them one at a time.
    drawIntoCanvas { it.nativeCanvas.drawPoints(points, paint.asFrameworkPaint()) }
}

/**
 * Dots [pitch] apart over the whole drawing area, leaving out those [include] says no to. Clip
 * first: the last ones may overshoot its edges.
 */
fun DrawScope.dotGrid(
    brush: Brush,
    pitch: Float,
    diameter: Float,
    include: (column: Int, row: Int) -> Boolean = { _, _ -> true },
) {
    // Worked out first: inside buildList, "size" is the list's own.
    val rows = ceil(size.height / pitch).toInt()
    val columns = ceil(size.width / pitch).toInt()
    val centres = buildList {
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                if (include(column, row)) add(Offset((column + 0.5f) * pitch, (row + 0.5f) * pitch))
            }
        }
    }
    dots(brush, centres, diameter)
}

/** Where the dots of [pattern] go, [pitch] apart: those that [include] says yes to. */
private fun centres(
    pattern: DotPattern,
    pitch: Float,
    left: Float = 0f,
    include: (column: Int, row: Int) -> Boolean = pattern::lit,
) = buildList {
    for (row in 0 until pattern.height) {
        for (column in 0 until pattern.width) {
            if (include(column, row)) add(Offset(left + (column + 0.5f) * pitch, (row + 0.5f) * pitch))
        }
    }
}

/** A picture in dots, on the screen's grid. [soft] is for the pattern's second tone, if it has one. */
@Composable
fun DotPicture(pattern: DotPattern, brush: Brush, modifier: Modifier = Modifier, soft: Brush = brush) {
    val pitch = LocalDensity.current.dotPitchPx()
    val strongDots = remember(pattern, pitch) { centres(pattern, pitch) }
    val softDots = remember(pattern, pitch) { centres(pattern, pitch, include = pattern::soft) }
    Canvas(modifier.onMatrix().size(dotSpan(pattern.width), dotSpan(pattern.height))) {
        dots(soft, softDots, pitch * DOT)
        dots(brush, strongDots, pitch * DOT)
    }
}

/** Strongest at the top and fading downwards, like the dots under a chart's line. */
private fun fading(colour: Color, top: Float, bottom: Float) =
    Brush.verticalGradient(listOf(colour.copy(alpha = colour.alpha * top), colour.copy(alpha = colour.alpha * bottom)))

/** An icon from [DotIcons], in two fading tones of [tint]. Without a [description], screen readers skip it. */
@Composable
fun DotIcon(
    pattern: DotPattern,
    description: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val spoken = if (description == null) Modifier else Modifier.semantics {
        contentDescription = description
        role = Role.Image
    }
    val strong = remember(tint) { fading(tint, top = 1f, bottom = 0.8f) }
    val soft = remember(tint) { fading(tint, top = 0.6f, bottom = 0.35f) }
    DotPicture(pattern, strong, modifier.then(spoken), soft)
}

/** 0 to 9, each five dots wide and seven tall. # is lit. */
private val digits = listOf(
    ".###. #...# #..## #.#.# ##..# #...# .###.",
    "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.",
    ".###. #...# ....# ...#. ..#.. .#... #####",
    "##### ...#. ..#.. ...#. ....# #...# .###.",
    "...#. ..##. .#.#. #..#. ##### ...#. ...#.",
    "##### #.... ####. ....# ....# #...# .###.",
    "..##. .#... #.... ####. #...# #...# .###.",
    "##### ....# ...#. ..#.. .#... .#... .#...",
    ".###. #...# #...# .###. #...# #...# .###.",
    ".###. #...# #...# .#### ....# ...#. .##..",
).map { DotPattern(it.split(" ")) }

/**
 * A whole number on a dot display, the dots not in use showing faintly. Its dots are big, each taking
 * three by three places on the grid.
 */
@Composable
fun DotNumber(number: String, lit: Color, unlit: Color, modifier: Modifier = Modifier) {
    // Each digit, and a column between digits.
    val columns = number.length * 6 - 1
    Canvas(
        modifier.onMatrix().size(dotSpan(columns * 3), dotSpan(7 * 3)).semantics { contentDescription = number },
    ) {
        val step = dotPitchPx() * 3
        fun all(lit: Boolean) = number.flatMapIndexed { place, digit ->
            val pattern = digits[digit.digitToInt()]
            centres(pattern, step, left = place * 6 * step) { column, row -> pattern.lit(column, row) == lit }
        }
        dots(SolidColor(unlit), all(lit = false), step * DOT)
        dots(SolidColor(lit), all(lit = true), step * DOT)
    }
}

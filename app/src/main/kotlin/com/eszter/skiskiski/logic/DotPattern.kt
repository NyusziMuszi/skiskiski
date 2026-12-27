package com.eszter.skiskiski.logic

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A picture made of dots, one string per row. # is lit, and o is lit in a softer second tone. */
class DotPattern(val rows: List<String>) {
    val width = rows.maxOf { it.length }
    val height = rows.size

    fun lit(column: Int, row: Int) = rows.getOrNull(row)?.getOrNull(column) == '#'

    fun soft(column: Int, row: Int) = rows.getOrNull(row)?.getOrNull(column) == 'o'

    /** Left becomes right. */
    fun mirrored() = DotPattern(rows.map { it.reversed() })

    fun upsideDown() = DotPattern(rows.reversed())

    /** Rows become columns, so an arrow pointing left points up. */
    fun transposed() = DotPattern(List(width) { row -> String(CharArray(height) { rows[it][row] }) })

    /** This one with [below] underneath. */
    operator fun plus(below: DotPattern) = DotPattern(rows + below.rows)
}

/** Written out as a picture: a row per line. */
fun dotPattern(picture: String) = DotPattern(picture.trimIndent().lines())

private fun pattern(columns: Int, rows: Int, lit: (column: Int, row: Int) -> Boolean) =
    DotPattern(List(rows) { row -> String(CharArray(columns) { if (lit(it, row)) '#' else '.' }) })

/** A solid block of dots. Its [corner] goes from 0, square, to half the shorter side, a pill. */
private fun block(columns: Int, rows: Int, corner: Float) = pattern(columns, rows) { column, row ->
    // How far into the corner's curve a dot is, sideways and up.
    fun into(place: Int, size: Int) = max(0f, abs(place - (size - 1) / 2f) - (size / 2f - corner))
    val across = into(column, columns)
    val up = into(row, rows)
    across * across + up * up <= corner * corner
}

/** A solid circle [size] dots across. With a smaller [corner] it is a rounded square instead. */
fun disc(size: Int, corner: Float = size / 2f) = block(size, size, corner)

/** The outermost dots of a block: a pill, or with a [corner] of 0 a square-cornered box. */
fun outline(columns: Int, rows: Int, corner: Float = min(columns, rows) / 2f): DotPattern {
    val whole = block(columns, rows, corner)
    return pattern(columns, rows) { x, y ->
        whole.lit(x, y) && !(whole.lit(x - 1, y) && whole.lit(x + 1, y) && whole.lit(x, y - 1) && whole.lit(x, y + 1))
    }
}

/** Only the outermost dots of [disc]. */
fun ring(size: Int, corner: Float = size / 2f) = outline(size, size, corner)

package com.eszter.skiskiski.logic

import kotlin.math.abs
import kotlin.random.Random

/**
 * The most dots each column of a ledge can hold: an uneven bank 2 to 4 deep, lower at the ends. The
 * two columns at each end stay bare, to clear rounded corners. The same [seed] always gives the same bank.
 */
fun bankLimits(columns: Int, seed: Int): IntArray {
    val random = Random(seed)
    var height = 2
    return IntArray(columns) { column ->
        val fromEnd = minOf(column, columns - 1 - column)
        if (fromEnd < 2) {
            0
        } else {
            height = (height + random.nextInt(-1, 2)).coerceIn(1, 3)
            minOf(height, fromEnd - 1) + 1
        }
    }
}

/** A dot shaken off a pile. [row] 0 is the bottom of the pile. */
data class LooseDot(val column: Int, val row: Int)

/** Snow lying on a ledge, as a number of dots per column. [saved] is what an earlier pile's [encode] gave. */
class SnowPile(private val limits: IntArray, saved: String = "") {
    // The ledge may have changed width since it was saved.
    private val heights = IntArray(limits.size) { column ->
        (saved.getOrNull(column)?.digitToIntOrNull() ?: 0).coerceAtMost(limits[column])
    }

    val columns get() = limits.size

    fun height(column: Int) = heights[column]

    /** As deep as it can get at [column]. */
    fun limit(column: Int) = limits[column]

    private fun hasRoom(column: Int) = column in limits.indices && heights[column] < limits[column]

    /** Adds a dot that came down on [column]. False if there was no room, so nothing changed. */
    fun land(column: Int): Boolean {
        var place = column
        // Rolls down anything steeper than one dot, so it heaps up rather than making towers.
        while (true) {
            place = listOf(place - 1, place + 1)
                .filter { hasRoom(it) && heights[it] <= heights[place] - 2 }
                .minByOrNull { heights[it] } ?: break
        }
        val settled = (place - 2..place + 2).filter(::hasRoom).minByOrNull { abs(it - place) } ?: return false
        heights[settled]++
        return true
    }

    /** Knocks the top dot off about half the columns, and says where those dots were. */
    fun shake(random: Random): List<LooseDot> = buildList {
        for (column in heights.indices) {
            if (heights[column] > 0 && random.nextBoolean()) {
                heights[column]--
                add(LooseDot(column, heights[column]))
            }
        }
    }

    /** One digit per column. */
    fun encode(): String = heights.joinToString("")
}

package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise

/**
 * Moves an exercise one place up ([by] = -1) or down (1) in the Log. Going past the end of Usual or
 * Sometimes carries it into the other list. [exercises] must be in list order. Returns only the ones
 * that changed, so none when it is already at the very top or bottom.
 */
fun moveExercise(exercises: List<Exercise>, id: Long, by: Int): List<Exercise> {
    val shown = exercises.filterNot { it.hidden }
    val place = shown.indexOfFirst { it.id == id }
    if (place < 0) return emptyList()
    val moving = shown[place]
    val other = shown.getOrNull(place + by)
    return when {
        other?.usual == moving.usual -> listOf(
            moving.copy(position = other.position),
            other.copy(position = moving.position),
        )
        // To the end of Usual.
        by < 0 && !moving.usual ->
            listOf(moving.copy(usual = true, position = exercises.maxOf { it.position } + 1))
        // To the start of Sometimes.
        by > 0 && moving.usual ->
            listOf(moving.copy(usual = false, position = exercises.minOf { it.position } - 1))
        else -> emptyList()
    }
}

package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.group

/**
 * Moves an exercise one place up ([by] = -1) or down (1) within its list. [exercises] must be in list
 * order. Returns the two that swapped, or none when it is already at the top or bottom of its list.
 */
fun moveExercise(exercises: List<Exercise>, id: Long, by: Int): List<Exercise> {
    val moving = exercises.find { it.id == id && !it.hidden } ?: return emptyList()
    val list = exercises.filter { !it.hidden && it.group == moving.group }
    val other = list.getOrNull(list.indexOf(moving) + by) ?: return emptyList()
    return listOf(moving.copy(position = other.position), other.copy(position = moving.position))
}

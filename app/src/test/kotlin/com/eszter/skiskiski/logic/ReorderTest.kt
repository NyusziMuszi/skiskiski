package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderTest {
    private fun listed(
        id: Long,
        type: ExerciseType = ExerciseType.WEIGHT,
        freeWeight: Boolean = false,
        hidden: Boolean = false,
    ) = exercise("Exercise $id", type, id = id)
        .copy(freeWeight = freeWeight, position = id.toInt(), hidden = hidden)

    // Machines 1 and 4 (2 is hidden), cardio 3, free weight 5.
    private val list = listOf(
        listed(1),
        listed(2, hidden = true),
        listed(3, ExerciseType.CARDIO),
        listed(4),
        listed(5, freeWeight = true),
    )

    private fun moved(id: Long, by: Int) = moveExercise(list, id, by).associate { it.id to it.position }

    @Test
    fun swapsWithTheNextOneInItsOwnList() {
        assertEquals(mapOf(1L to 4, 4L to 1), moved(1, 1))
        assertEquals(mapOf(4L to 1, 1L to 4), moved(4, -1))
    }

    @Test
    fun nothingMovesPastTheTopOrBottomOfItsList() {
        assertEquals(emptyList<Exercise>(), moveExercise(list, 1, -1))
        assertEquals(emptyList<Exercise>(), moveExercise(list, 4, 1))
        assertEquals(emptyList<Exercise>(), moveExercise(list, 3, 1))
        assertEquals(emptyList<Exercise>(), moveExercise(list, 5, -1))
    }
}

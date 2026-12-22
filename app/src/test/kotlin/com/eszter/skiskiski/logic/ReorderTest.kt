package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise
import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderTest {
    private fun listed(id: Long, usual: Boolean = true, hidden: Boolean = false) =
        exercise("Exercise $id", id = id).copy(usual = usual, position = id.toInt(), hidden = hidden)

    private val list = listOf(listed(1), listed(2, hidden = true), listed(3), listed(4, usual = false))

    /** The two lists as the database would hand them back after the move, hidden ones left out. */
    private fun after(id: Long, by: Int, from: List<Exercise> = list): Pair<List<Long>, List<Long>> {
        val changed = moveExercise(from, id, by).associateBy { it.id }
        val (usual, sometimes) = from.map { changed[it.id] ?: it }
            .filterNot { it.hidden }
            .sortedWith(compareBy({ it.position }, { it.id }))
            .partition { it.usual }
        return usual.map { it.id } to sometimes.map { it.id }
    }

    @Test
    fun swapsWithTheNextOneShown() {
        assertEquals(listOf(3L, 1L) to listOf(4L), after(3, -1))
        assertEquals(listOf(3L, 1L) to listOf(4L), after(1, 1))
    }

    @Test
    fun goingPastTheEndOfAListChangesList() {
        assertEquals(listOf(1L, 3L, 4L) to emptyList<Long>(), after(4, -1))
        assertEquals(listOf(1L) to listOf(3L, 4L), after(3, 1))
    }

    @Test
    fun anEmptyListCanBeMovedInto() {
        val onlyUsual = listOf(listed(1), listed(2))
        assertEquals(listOf(1L) to listOf(2L), after(2, 1, onlyUsual))
    }

    @Test
    fun nothingMovesPastTheTopOrBottom() {
        assertEquals(emptyList<Exercise>(), moveExercise(list, 1, -1))
        assertEquals(emptyList<Exercise>(), moveExercise(list, 4, 1))
    }
}

package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PrefillTest {
    private val deadlift = exercise("Deadlift")
    private val today = day("2026-12-19")

    @Test
    fun noHistoryGivesDefaultsWithBlankWeight() {
        val rows = setRows(deadlift, emptyList(), today)
        assertEquals(listOf(1, 2, 3), rows.map { it.number })
        assertEquals(listOf(5, 5, 5), rows.map { it.reps })
        assertNull(rows.first().weightKg)
    }

    @Test
    fun copiesTheMostRecentEarlierVisit() {
        val history = listOf(
            entry("2026-12-01", 1, 50.0, 5),
            entry("2026-12-15", 1, 60.0, 5),
            entry("2026-12-15", 2, 62.5, 4),
        )
        val rows = setRows(deadlift, history, today)
        assertEquals(listOf(60.0, 62.5), rows.map { it.weightKg })
        assertEquals(listOf(5, 4), rows.map { it.reps })
        assertNull(rows.first().done)
    }

    @Test
    fun perSideSetsCopyBothSides() {
        val lunge = exercise("Lunge", ExerciseType.OPTIONAL_WEIGHT, perSide = true)
        assertEquals(listOf(5, 5, 5), setRows(lunge, emptyList(), today).map { it.repsRight })

        val history = listOf(entry("2026-12-15", 1, reps = 10, repsRight = 8))
        val row = setRows(lunge, history, today).first()
        assertEquals(10, row.reps)
        assertEquals(8, row.repsRight)
    }

    @Test
    fun anOldSetWithoutARightSideCopiesTheLeft() {
        val lunge = exercise("Lunge", ExerciseType.OPTIONAL_WEIGHT, perSide = true)
        val row = setRows(lunge, listOf(entry("2026-12-15", reps = 9)), today).first()
        assertEquals(9, row.repsRight)
    }

    @Test
    fun otherExercisesHaveNoRightSide() {
        val history = listOf(entry("2026-12-15", 1, 60.0, 5, repsRight = 4))
        assertNull(setRows(deadlift, history, today).first().repsRight)
    }

    @Test
    fun aHeavierSetTodayCarriesOnToTheRest() {
        val history = (1..3).map { entry("2026-12-15", it, 60.0, 5) } +
            entry("2026-12-19", 1, 65.0, 5)
        val rows = setRows(deadlift, history, today)
        assertNotNull(rows[0].done)
        assertEquals(listOf(65.0, 65.0, 65.0), rows.map { it.weightKg })
    }

    @Test
    fun aPyramidKeepsItsOwnWeights() {
        val history = listOf(
            entry("2026-12-15", 1, 40.0, 5),
            entry("2026-12-15", 2, 50.0, 5),
            entry("2026-12-19", 1, 42.5, 5),
        )
        assertEquals(listOf(42.5, 50.0), setRows(deadlift, history, today).map { it.weightKg })
    }

    @Test
    fun aLightWarmUpDoesNotCarryOn() {
        val history = listOf(
            entry("2026-12-15", 1, 40.0, 5, warmup = true),
            entry("2026-12-15", 2, 40.0, 5),
            entry("2026-12-19", 1, 20.0, 5, warmup = true),
        )
        assertEquals(listOf(20.0, 40.0), setRows(deadlift, history, today).map { it.weightKg })
    }

    @Test
    fun rowsCanBeAddedAndRemovedButTickedSetsStay() {
        val history = listOf(entry("2026-12-19", 3, 60.0, 5))
        assertEquals(4, setRows(deadlift, history, today, rowCount = 4).size)
        assertEquals(3, setRows(deadlift, history, today, rowCount = 1).size)
    }

    @Test
    fun setsSharingANumberAreAllShown() {
        val history = listOf(entry("2026-12-19", 1, 60.0, 5), entry("2026-12-19", 1, 70.0, 5))
        assertEquals(listOf(60.0, 70.0, 70.0), setRows(deadlift, history, today).map { it.weightKg })
    }

    @Test
    fun cardioCopiesTimeAndLevel() {
        val stairs = exercise("Stairclimb", ExerciseType.CARDIO)
        val rows = setRows(stairs, listOf(entry("2026-12-15", seconds = 1200, level = 8.0)), today)
        assertEquals(1, rows.size)
        assertEquals(1200, rows[0].seconds)
        assertEquals(8.0, rows[0].level!!, 0.0)
        assertNull(rows[0].reps)
    }
}

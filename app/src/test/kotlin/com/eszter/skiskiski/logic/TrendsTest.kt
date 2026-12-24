package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrendsTest {
    private val today = day("2026-12-19")

    @Test
    fun onePointPerVisitUsingTheHeaviestWorkingSet() {
        val history = listOf(
            entry("2026-10-01", 1, 80.0, 1, warmup = true),
            entry("2026-10-01", 2, 40.0, 5),
            entry("2026-10-01", 3, 45.0, 5),
            entry("2026-12-15", 1, 50.0, 5),
        )
        val points = points(history, Metric.WEIGHT)
        assertEquals(listOf(45.0, 50.0), points.map { it.value })
        assertEquals("+5 kg since October", changeText(points, Metric.WEIGHT, today))
    }

    @Test
    fun rangeDropsOlderVisits() {
        val points = listOf(Point(day("2026-01-05"), 40.0), Point(day("2026-12-15"), 50.0))
        assertEquals(1, inRange(points, Range.THREE_MONTHS, today).size)
        assertEquals(2, inRange(points, Range.ALL, today).size)
        assertNull(changeText(inRange(points, Range.THREE_MONTHS, today), Metric.WEIGHT, today))
    }

    @Test
    fun bodyweightExercisesShowRepsOnly() {
        val history = listOf(entry("2026-12-15", reps = 12))
        assertEquals(listOf(Metric.REPS), metricsFor(ExerciseType.OPTIONAL_WEIGHT, history))
    }

    @Test
    fun cardioAddsUpTheTime() {
        val history = listOf(entry("2026-12-15", 1, seconds = 600), entry("2026-12-15", 2, seconds = 300))
        assertEquals(15.0, points(history, Metric.MINUTES).single().value, 0.0)
    }

    @Test
    fun caloriesPerMinuteOnlyCountsSetsWithCalories() {
        val history = listOf(
            entry("2026-12-15", 1, seconds = 1200, calories = 300),
            entry("2026-12-15", 2, seconds = 600),
        )
        assertEquals(15.0, points(history, Metric.CALORIES_PER_MINUTE).single().value, 0.0)
        assertEquals(listOf(Metric.MINUTES, Metric.CALORIES_PER_MINUTE), metricsFor(ExerciseType.CARDIO, history))
        assertEquals("30 min, 300 kcal", setSummary(ExerciseType.CARDIO, history))
    }

    @Test
    fun floorsAddUp() {
        val history = listOf(
            entry("2026-12-15", 1, seconds = 600, level = 8.0, floors = 40),
            entry("2026-12-15", 2, seconds = 300, level = 8.0, floors = 20),
        )
        assertEquals(60.0, points(history, Metric.FLOORS).single().value, 0.0)
        assertEquals("15 min, level 8, 60 floors", setSummary(ExerciseType.CARDIO, history))
    }

    @Test
    fun perSideRepsChartTheWeakerSide() {
        val history = listOf(
            entry("2026-12-15", 1, reps = 12, repsRight = 9),
            entry("2026-12-15", 2, reps = 10, repsRight = 10),
        )
        assertEquals(10.0, points(history, Metric.REPS).single().value, 0.0)
    }

    @Test
    fun perSideSummaries() {
        val type = ExerciseType.OPTIONAL_WEIGHT
        val even = (1..3).map { entry("2026-12-15", it, reps = 10, repsRight = 10) }
        assertEquals("3 × 10 each side", setSummary(type, even))
        val weighted = (1..3).map { entry("2026-12-15", it, 5.0, 10, repsRight = 10) }
        assertEquals("3 × 10 each side at 5 kg", setSummary(type, weighted))
        val uneven = even + entry("2026-12-15", 4, reps = 10, repsRight = 8)
        assertEquals("10, 10, 10, 10/8 (left/right)", setSummary(type, uneven))
    }

    @Test
    fun summaries() {
        val even = (1..3).map { entry("2026-12-15", it, 40.0, 5) }
        assertEquals("3 × 5 at 40 kg", setSummary(ExerciseType.WEIGHT, even))
        val tired = even + entry("2026-12-15", 4, 40.0, 4)
        assertEquals("40 kg: 5, 5, 5, 4", setSummary(ExerciseType.WEIGHT, tired))
        val cardio = listOf(entry("2026-12-15", seconds = 1200, level = 7.5))
        assertEquals("20 min, level 7.5", setSummary(ExerciseType.CARDIO, cardio))
    }
}

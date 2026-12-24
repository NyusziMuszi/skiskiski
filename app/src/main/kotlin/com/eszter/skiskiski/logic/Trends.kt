package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class Metric(val label: String, val unit: String) {
    WEIGHT("Weight", "kg"),
    REPS("Reps", "reps"),
    MINUTES("Time", "min"),
    LEVEL("Level", "levels"),
    CALORIES_PER_MINUTE("Calories per min", "kcal/min"),
    FLOORS("Floors", "floors"),
}

enum class Range(val label: String, val months: Long?) {
    THREE_MONTHS("3 months", 3),
    SIX_MONTHS("6 months", 6),
    ALL("All", null),
}

data class Point(val day: Long, val value: Double)

/**
 * One point per visit: the best weight, reps or level, or the total time or floors. No warm-ups.
 * For a per-side set the reps are the weaker side's, as that is what both sides managed.
 */
fun points(history: List<SetEntry>, metric: Metric): List<Point> =
    history.filterNot { it.warmup }
        .groupBy { it.day }
        .mapNotNull { (day, sets) ->
            val value = when (metric) {
                Metric.WEIGHT -> sets.mapNotNull { it.weightKg }.filter { it > 0 }.maxOrNull()
                Metric.REPS -> sets.mapNotNull { set -> set.reps?.let { minOf(it, set.repsRight ?: it) } }.maxOrNull()?.toDouble()
                Metric.MINUTES -> sets.sumOf { it.seconds ?: 0 }.takeIf { it > 0 }?.let { it / 60.0 }
                Metric.LEVEL -> sets.mapNotNull { it.level }.maxOrNull()
                Metric.CALORIES_PER_MINUTE -> caloriesPerMinute(sets)
                Metric.FLOORS -> sets.sumOf { it.floors ?: 0 }.takeIf { it > 0 }?.toDouble()
            }
            value?.let { Point(day, it) }
        }
        .sortedBy { it.day }

/** How hard a visit was, however long it lasted. Sets without calories don't dilute it. */
private fun caloriesPerMinute(sets: List<SetEntry>): Double? {
    val counted = sets.filter { (it.calories ?: 0) > 0 && (it.seconds ?: 0) > 0 }
    if (counted.isEmpty()) return null
    val perMinute = counted.sumOf { it.calories ?: 0 } * 60.0 / counted.sumOf { it.seconds ?: 0 }
    return (perMinute * 10).roundToInt() / 10.0
}

/** The metrics with something to show, main one first. */
fun metricsFor(type: ExerciseType, history: List<SetEntry>): List<Metric> {
    val wanted = when (type) {
        ExerciseType.CARDIO -> listOf(Metric.MINUTES, Metric.LEVEL, Metric.CALORIES_PER_MINUTE, Metric.FLOORS)
        ExerciseType.REPS_ONLY -> listOf(Metric.REPS)
        else -> listOf(Metric.WEIGHT, Metric.REPS)
    }
    return wanted.filter { points(history, it).isNotEmpty() }
}

fun inRange(points: List<Point>, range: Range, today: Long): List<Point> {
    val months = range.months ?: return points
    val from = LocalDate.ofEpochDay(today).minusMonths(months).toEpochDay()
    return points.filter { it.day >= from }
}

/** e.g. "+5 kg since October". Null with fewer than two visits to compare. */
fun changeText(points: List<Point>, metric: Metric, today: Long): String? {
    if (points.size < 2) return null
    val change = points.last().value - points.first().value
    val first = LocalDate.ofEpochDay(points.first().day)
    val pattern = if (first.year == LocalDate.ofEpochDay(today).year) "MMMM" else "MMMM yyyy"
    val since = "since ${first.format(DateTimeFormatter.ofPattern(pattern, Locale.UK))}"
    if (change == 0.0) return "No change $since"
    val sign = if (change > 0) "+" else "−"
    return "$sign${formatNumber(kotlin.math.abs(change))} ${metric.unit} $since"
}

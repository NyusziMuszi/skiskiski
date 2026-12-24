package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 40.0 -> "40", 42.5 -> "42.5". */
fun formatNumber(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** "10", or "10/8" (left/right) when a per-side set differs between the sides. Null without reps. */
private fun repsText(set: SetEntry): String? {
    val left = set.reps ?: return null
    val right = set.repsRight
    return if (right == null || right == left) "$left" else "$left/$right"
}

/**
 * One line for a visit, e.g. "3 × 5 at 40 kg", "3 × 10 each side" or "20 min, level 8, 380 kcal".
 * Warm-ups are left out.
 */
fun setSummary(type: ExerciseType, sets: List<SetEntry>): String {
    val work = sets.filterNot { it.warmup }.ifEmpty { sets }
    if (work.isEmpty()) return ""

    if (type == ExerciseType.CARDIO) {
        val seconds = work.sumOf { it.seconds ?: 0 }
        val level = work.mapNotNull { it.level }.maxOrNull()
        val calories = work.sumOf { it.calories ?: 0 }
        val floors = work.sumOf { it.floors ?: 0 }
        return listOfNotNull(
            "${formatNumber(seconds / 60.0)} min".takeIf { seconds > 0 },
            level?.let { "level ${formatNumber(it)}" },
            "$calories kcal".takeIf { calories > 0 },
            (if (floors == 1) "1 floor" else "$floors floors").takeIf { floors > 0 },
        ).joinToString(", ").ifEmpty { "Done" }
    }

    val count = if (work.size == 1) "1 set" else "${work.size} sets"
    val weights = work.map { if (type == ExerciseType.REPS_ONLY) 0.0 else it.weightKg ?: 0.0 }
    if (weights.distinct().size > 1) return "$count, up to ${formatNumber(weights.max())} kg"

    val weight = weights.first()
    val reps = work.mapNotNull(::repsText)
    val sided = work.any { it.repsRight != null }
    val uneven = work.any { it.repsRight != null && it.repsRight != it.reps }
    val side = if (uneven) " (left/right)" else " each side"
    val unit = if (sided) side else " reps"
    return when {
        reps.size < work.size -> if (weight > 0) "$count at ${formatNumber(weight)} kg" else count
        reps.distinct().size == 1 ->
            if (weight > 0) "${work.size} × ${reps.first()}${if (sided) side else ""} at ${formatNumber(weight)} kg"
            else "${work.size} × ${reps.first()}$unit"
        weight > 0 -> "${formatNumber(weight)} kg: ${reps.joinToString()}${if (sided) side else ""}"
        else -> "${reps.joinToString()}$unit"
    }
}

private val weekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale.UK)
private val dayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.UK)
private val dayYearFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)

/** "Today", "Yesterday", "Tuesday" within the past week, otherwise "15 Dec". */
fun relativeDay(day: Long, today: Long): String {
    val date = LocalDate.ofEpochDay(day)
    return when (today - day) {
        0L -> "Today"
        1L -> "Yesterday"
        in 2L..6L -> date.format(weekdayFormat)
        else -> date.format(
            if (date.year == LocalDate.ofEpochDay(today).year) dayFormat else dayYearFormat,
        )
    }
}

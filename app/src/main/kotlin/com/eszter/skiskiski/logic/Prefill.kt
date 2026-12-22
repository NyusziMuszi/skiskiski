package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry

/** One row on the exercise screen. [done] is the saved set, or null if not ticked yet. */
data class SetRow(
    val number: Int,
    val weightKg: Double?,
    val reps: Int?,
    /** The right side, only for a per-side exercise. [reps] is then the left. */
    val repsRight: Int?,
    val seconds: Int?,
    val level: Double?,
    val warmup: Boolean,
    val done: SetEntry?,
)

private val inSetOrder = compareBy<SetEntry>({ it.setNumber }, { it.id })

/** One exercise's sets on the most recent day before [day]. Empty if there is none. */
fun previousVisit(history: List<SetEntry>, day: Long): List<SetEntry> {
    val last = history.filter { it.day < day }.maxOfOrNull { it.day } ?: return emptyList()
    return history.filter { it.day == last }.sortedWith(inSetOrder)
}

/**
 * The rows for [day]: ticked sets as saved, the rest copied from the previous visit.
 * [history] holds this exercise's sets only. [rowCount] is set once rows are added or removed.
 */
fun setRows(exercise: Exercise, history: List<SetEntry>, day: Long, rowCount: Int? = null): List<SetRow> {
    val template = previousVisit(history, day)

    // Two sets can share a number after an import, so later ones move down a row.
    val done = sortedMapOf<Int, SetEntry>()
    var last = 0
    history.filter { it.day == day }.sortedWith(inSetOrder).forEach {
        last = maxOf(it.setNumber, last + 1)
        done[last] = it
    }

    val usualCount = if (template.isEmpty()) exercise.defaultSets else template.size
    val count = maxOf(rowCount ?: usualCount, last, 1)

    return (1..count).map { number ->
        val saved = done[number]
        if (saved != null) {
            SetRow(number, saved.weightKg, saved.reps, saved.repsRight, saved.seconds, saved.level, saved.warmup, saved)
        } else {
            val base = template.getOrNull(number - 1) ?: template.lastOrNull()
            val warmup = template.getOrNull(number - 1)?.warmup ?: false
            var weight = base?.weightKg
            var level = base?.level

            // A change made earlier today carries on to the sets that matched it last time.
            val earlier = done.headMap(number).entries.lastOrNull()
            if (earlier != null && earlier.value.warmup == warmup) {
                val was = template.getOrNull(earlier.key - 1) ?: template.lastOrNull()
                if (was?.weightKg == base?.weightKg) weight = earlier.value.weightKg
                if (was?.level == base?.level) level = earlier.value.level
            }

            val reps = base?.reps ?: exercise.defaultReps.takeIf { exercise.type != ExerciseType.CARDIO }
            // Older sets from before the exercise was made per-side have no right value: copy the left.
            val sided = exercise.perSide && exercise.type != ExerciseType.CARDIO

            SetRow(
                number = number,
                weightKg = weight,
                reps = reps,
                repsRight = if (sided) base?.repsRight ?: reps else null,
                seconds = base?.seconds,
                level = level,
                warmup = warmup,
                done = null,
            )
        }
    }
}

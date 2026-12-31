package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.CardioExtra
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.MACHINE_STEP
import com.eszter.skiskiski.data.SetEntry

/** What to do with one exercise name found in a file. */
sealed interface Choice {
    data class Existing(val exerciseId: Long) : Choice
    data object AddNew : Choice
    data object Skip : Choice
}

/** Hevy names (without the equipment in brackets) for exercises called something else here. */
private val aliases = mapOf(
    "stair machine" to "stairclimb",
    "stair climber" to "stairclimb",
    "stair climbing" to "stairclimb",
    "stairmaster" to "stairclimb",
    "elliptical trainer" to "elliptical",
    "elliptical machine" to "elliptical",
    "rowing" to "rowing machine",
    "leg press" to "horizontal leg press",
    "leg press horizontal" to "horizontal leg press",
    "hyperextension" to "back extension",
    "triceps pushdown" to "triceps rope pulldown",
    "triceps rope pushdown" to "triceps rope pulldown",
    "rope pushdown" to "triceps rope pulldown",
    "lateral raise" to "lateral raise with lunge",
    "lunge" to "lateral raise with lunge",
)

/** The 5-rep lifts here are barbell ones, so a dumbbell version is a different exercise. */
private val barbellOnly = setOf("deadlift", "bench press", "overhead press")

private val freeWeightEquipment = listOf("barbell", "dumbbell", "kettlebell")

private fun plain(name: String): String =
    name.lowercase()
        .replace(Regex("\\(.*?\\)"), " ")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .replace(Regex("\\btricep\\b"), "triceps")

/** The exercise an imported name most likely means, or null if there's no good match. */
fun suggestMatch(importedName: String, exercises: List<Exercise>): Exercise? {
    exercises.find { it.name.equals(importedName, ignoreCase = true) }?.let { return it }

    val name = plain(importedName)
    val equipment = Regex("\\((.*?)\\)").find(importedName.lowercase())?.groupValues?.get(1)
    if (name in barbellOnly && equipment != null && equipment != "barbell") return null

    return exercises.find { plain(it.name) == name }
        ?: aliases[name]?.let { alias -> exercises.find { plain(it.name) == alias } }
}

private fun newExercise(name: String, sets: List<ImportedSet>): Exercise {
    val type = sets.firstNotNullOfOrNull { it.type } ?: when {
        sets.any { (it.weightKg ?: 0.0) > 0 } -> ExerciseType.WEIGHT
        sets.any { it.reps != null } -> ExerciseType.OPTIONAL_WEIGHT
        else -> ExerciseType.CARDIO
    }
    return Exercise(
        name = name,
        type = type,
        // Hevy names carry the equipment, e.g. "Curl (Dumbbell)".
        freeWeight = sets.firstNotNullOfOrNull { it.freeWeight }
            ?: freeWeightEquipment.any { "($it)" in name.lowercase() },
        perSide = sets.firstNotNullOfOrNull { it.perSide } ?: false,
        extra = sets.firstNotNullOfOrNull { it.extra } ?: CardioExtra.NONE,
        position = 0,
        defaultSets = if (type == ExerciseType.CARDIO) 1 else 3,
        defaultReps = 10,
        // Hevy names carry the equipment, e.g. "Leg Extension (Machine)".
        stepKg = if ("(machine)" in name.lowercase()) MACHINE_STEP else 2.5,
    )
}

/**
 * What to save for the chosen matches, ready for [com.eszter.skiskiski.data.GymDao.importSets].
 * A set's exerciseId of -1 means the first new exercise, -2 the second.
 */
fun buildImport(
    sets: List<ImportedSet>,
    choices: Map<String, Choice>,
): Pair<List<Exercise>, List<SetEntry>> {
    val newExercises = mutableListOf<Exercise>()
    val entries = sets.groupBy { it.exerciseName }.flatMap { (name, group) ->
        val id = when (val choice = choices[name]) {
            is Choice.Existing -> choice.exerciseId
            Choice.AddNew -> {
                newExercises.add(newExercise(name, group))
                -newExercises.size.toLong()
            }
            Choice.Skip, null -> return@flatMap emptyList()
        }
        group.map {
            SetEntry(
                exerciseId = id,
                day = it.day,
                loggedAt = it.loggedAt,
                setNumber = it.setNumber,
                weightKg = it.weightKg,
                reps = it.reps,
                repsRight = it.repsRight,
                seconds = it.seconds,
                level = it.level,
                calories = it.calories,
                floors = it.floors,
                warmup = it.warmup,
                setKey = it.setKey,
            )
        }
    }
    return newExercises to entries
}

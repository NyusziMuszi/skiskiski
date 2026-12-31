package com.eszter.skiskiski.data

import com.eszter.skiskiski.data.ExerciseType.CARDIO
import com.eszter.skiskiski.data.ExerciseType.OPTIONAL_WEIGHT
import com.eszter.skiskiski.data.ExerciseType.REPS_ONLY
import com.eszter.skiskiski.data.ExerciseType.WEIGHT

private const val BARBELL_STEP = 2.5

/**
 * Matrix weight stacks are built in pounds: most machines have 10 lb plates (4.5 kg),
 * the calf extension 20 lb plates (9 kg).
 */
const val MACHINE_STEP = 4.5
const val HEAVY_MACHINE_STEP = 9.0

/** Added on first run. All of them can be renamed, reordered or hidden in the app. */
fun starterExercises(): List<Exercise> {
    fun exercise(
        name: String,
        type: ExerciseType,
        sets: Int = 3,
        reps: Int = 10,
        step: Double = MACHINE_STEP,
        freeWeight: Boolean = false,
        perSide: Boolean = false,
        extra: CardioExtra = CardioExtra.NONE,
    ) = Exercise(
        name = name,
        type = type,
        freeWeight = freeWeight,
        position = 0,
        defaultSets = if (type == CARDIO) 1 else sets,
        defaultReps = reps,
        stepKg = step,
        perSide = perSide,
        extra = extra,
    )

    return listOf(
        exercise("Stairclimb", CARDIO, extra = CardioExtra.FLOORS),
        exercise("Elliptical", CARDIO, extra = CardioExtra.CALORIES),
        exercise("Rowing machine", CARDIO),
        exercise("Back extension", WEIGHT),
        exercise("Horizontal leg press", WEIGHT),
        exercise("Lat pulldown", WEIGHT),
        exercise("Lying leg curl", WEIGHT),
        exercise("Leg extension", WEIGHT),
        exercise("Calf extension", WEIGHT, step = HEAVY_MACHINE_STEP),
        exercise("Hip abduction", WEIGHT),
        exercise("Hip adduction", WEIGHT),
        exercise("Triceps rope pulldown", WEIGHT),
        exercise("Hanging knee raise", REPS_ONLY, freeWeight = true),
        exercise("Deadlift", WEIGHT, freeWeight = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Overhead press", WEIGHT, freeWeight = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Bench press", WEIGHT, freeWeight = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Lateral raise with lunge", OPTIONAL_WEIGHT, freeWeight = true, step = BARBELL_STEP, perSide = true),
        exercise("Squat", OPTIONAL_WEIGHT, freeWeight = true, step = BARBELL_STEP),
    ).mapIndexed { index, exercise -> exercise.copy(position = index) }
}

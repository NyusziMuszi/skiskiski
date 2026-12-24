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
        usual: Boolean,
        sets: Int = 3,
        reps: Int = 10,
        step: Double = MACHINE_STEP,
        perSide: Boolean = false,
        extra: CardioExtra = CardioExtra.NONE,
    ) = Exercise(
        name = name,
        type = type,
        usual = usual,
        position = 0,
        defaultSets = if (type == CARDIO) 1 else sets,
        defaultReps = reps,
        stepKg = step,
        perSide = perSide,
        extra = extra,
    )

    return listOf(
        exercise("Stairclimb", CARDIO, usual = true, extra = CardioExtra.FLOORS),
        exercise("Elliptical", CARDIO, usual = true, extra = CardioExtra.CALORIES),
        exercise("Hanging knee raise", REPS_ONLY, usual = true),
        exercise("Back extension", WEIGHT, usual = true),
        exercise("Horizontal leg press", WEIGHT, usual = true),
        exercise("Deadlift", WEIGHT, usual = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Overhead press", WEIGHT, usual = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Bench press", WEIGHT, usual = true, sets = 5, reps = 5, step = BARBELL_STEP),
        exercise("Lat pulldown", WEIGHT, usual = true),
        exercise("Lying leg curl", WEIGHT, usual = true),
        exercise("Leg extension", WEIGHT, usual = true),
        exercise("Calf extension", WEIGHT, usual = true, step = HEAVY_MACHINE_STEP),
        exercise("Rowing machine", CARDIO, usual = false),
        exercise("Hip abduction", WEIGHT, usual = false),
        exercise("Hip adduction", WEIGHT, usual = false),
        exercise("Triceps rope pulldown", WEIGHT, usual = false),
        exercise("Lateral raise with lunge", OPTIONAL_WEIGHT, usual = false, step = BARBELL_STEP, perSide = true),
        exercise("Squat", OPTIONAL_WEIGHT, usual = false, step = BARBELL_STEP),
    ).mapIndexed { index, exercise -> exercise.copy(position = index) }
}

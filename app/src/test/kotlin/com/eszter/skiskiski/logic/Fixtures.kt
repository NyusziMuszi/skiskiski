package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry
import java.time.LocalDate

fun day(text: String): Long = LocalDate.parse(text).toEpochDay()

private var nextId = 1L

fun entry(
    date: String,
    number: Int = 1,
    weight: Double? = null,
    reps: Int? = null,
    repsRight: Int? = null,
    seconds: Int? = null,
    level: Double? = null,
    calories: Int? = null,
    floors: Int? = null,
    warmup: Boolean = false,
    exerciseId: Long = 1,
): SetEntry {
    val id = nextId++
    return SetEntry(
        id = id,
        exerciseId = exerciseId,
        day = day(date),
        loggedAt = id,
        setNumber = number,
        weightKg = weight,
        reps = reps,
        repsRight = repsRight,
        seconds = seconds,
        level = level,
        calories = calories,
        floors = floors,
        warmup = warmup,
        setKey = "test|$id",
    )
}

fun exercise(
    name: String,
    type: ExerciseType = ExerciseType.WEIGHT,
    id: Long = 1,
    perSide: Boolean = false,
) =
    Exercise(
        id = id,
        name = name,
        type = type,
        freeWeight = false,
        position = 0,
        defaultSets = if (type == ExerciseType.CARDIO) 1 else 3,
        defaultReps = 5,
        stepKg = 2.5,
        perSide = perSide,
    )

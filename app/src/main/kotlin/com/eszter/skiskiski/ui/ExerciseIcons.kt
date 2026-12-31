package com.eszter.skiskiski.ui

import androidx.annotation.DrawableRes
import com.eszter.skiskiski.R
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType

/** Words looked for in a name. The first match wins, so "triceps pulldown" comes before "pulldown". */
private val iconWords = listOf(
    "stair" to R.drawable.ic_ex_stairs,
    "elliptical" to R.drawable.ic_ex_elliptical,
    "spinning" to R.drawable.ic_ex_spinning,
    "spin bike" to R.drawable.ic_ex_spinning,
    "spin class" to R.drawable.ic_ex_spinning,
    "cycling" to R.drawable.ic_ex_spinning,
    "knee raise" to R.drawable.ic_ex_knee_raise,
    "leg raise" to R.drawable.ic_ex_knee_raise,
    "back extension" to R.drawable.ic_ex_back_extension,
    "hyperextension" to R.drawable.ic_ex_back_extension,
    "leg press" to R.drawable.ic_ex_leg_press,
    "deadlift" to R.drawable.ic_ex_deadlift,
    "overhead press" to R.drawable.ic_ex_overhead_press,
    "shoulder press" to R.drawable.ic_ex_overhead_press,
    "bench press" to R.drawable.ic_ex_bench_press,
    "tricep" to R.drawable.ic_ex_triceps,
    "pushdown" to R.drawable.ic_ex_triceps,
    "pulldown" to R.drawable.ic_ex_lat_pulldown,
    "chin up" to R.drawable.ic_ex_assisted_chin_up,
    "chin-up" to R.drawable.ic_ex_assisted_chin_up,
    "chinup" to R.drawable.ic_ex_assisted_chin_up,
    "lying leg curl" to R.drawable.ic_ex_leg_curl,
    "leg curl" to R.drawable.ic_ex_seated_leg_curl,
    "leg extension" to R.drawable.ic_ex_leg_extension,
    "calf" to R.drawable.ic_ex_calf_raise,
    "rowing" to R.drawable.ic_ex_rowing,
    "hip thrust" to R.drawable.ic_ex_hip_thrust,
    "standing abduct" to R.drawable.ic_ex_standing_abduction,
    "standing hip abduct" to R.drawable.ic_ex_standing_abduction,
    "abduct" to R.drawable.ic_ex_abduction,
    "adduct" to R.drawable.ic_ex_adduction,
    "bent over row" to R.drawable.ic_ex_bent_over_row,
    "bent-over row" to R.drawable.ic_ex_bent_over_row,
    "barbell row" to R.drawable.ic_ex_bent_over_row,
    "lateral raise" to R.drawable.ic_ex_lateral_raise,
    "squat" to R.drawable.ic_ex_squat,
    "booty builder" to R.drawable.ic_ex_hip_thrust,
)

/** Picked from the name, so nothing extra is stored. Unknown names get a heartbeat or a dumbbell. */
@DrawableRes
fun exerciseIcon(exercise: Exercise): Int {
    val name = exercise.name.lowercase()
    return iconWords.firstOrNull { (word, _) -> word in name }?.second
        ?: if (exercise.type == ExerciseType.CARDIO) R.drawable.ic_ex_cardio else R.drawable.ic_ex_weights
}

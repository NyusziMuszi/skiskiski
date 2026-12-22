package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.SetEntry
import java.time.LocalDate

fun gymDays(sets: List<SetEntry>): Set<Long> = sets.mapTo(HashSet()) { it.day }

/** The Monday of the week [day] is in. */
fun weekStart(day: Long): Long = day - (LocalDate.ofEpochDay(day).dayOfWeek.value - 1)

fun visitsInWeek(days: Set<Long>, day: Long): Int {
    val monday = weekStart(day)
    return (monday..monday + 6).count { it in days }
}

/** Today and the six days before it, so nothing resets on a Monday. */
fun visitsInLast7Days(days: Set<Long>, today: Long): Int = (today - 6..today).count { it in days }

/** How well the skier on the home screen is doing, best first. */
enum class SkiForm { GREAT, STEADY, WOBBLY, SHAKY, FALLEN }

/** Meeting the goal is great, no visits is a fall, and the rest is how much of the goal was met. */
fun skiForm(visits: Int, goal: Int): SkiForm = when {
    visits <= 0 -> SkiForm.FALLEN
    visits >= goal -> SkiForm.GREAT
    visits * 4 >= goal * 3 -> SkiForm.STEADY
    visits * 2 >= goal -> SkiForm.WOBBLY
    else -> SkiForm.SHAKY
}

/**
 * How many more visits fit before the trip at [weeklyGoal] a week. Counts today, not the trip
 * day, and allows for visits already made this week and days running out.
 */
fun visitsLeft(days: Set<Long>, today: Long, tripDay: Long, weeklyGoal: Int): Int {
    var total = 0
    var monday = weekStart(today)
    while (today < tripDay && monday < tripDay) {
        val wanted = maxOf(weeklyGoal - visitsInWeek(days, monday), 0)
        val free = (maxOf(monday, today) until minOf(monday + 7, tripDay)).count { it !in days }
        total += minOf(wanted, free)
        monday += 7
    }
    return total
}

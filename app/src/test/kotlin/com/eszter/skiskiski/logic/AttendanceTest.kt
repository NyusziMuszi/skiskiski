package com.eszter.skiskiski.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceTest {
    private val trip = day("2027-02-28")

    @Test
    fun weeksStartOnMonday() {
        assertEquals(day("2026-12-14"), weekStart(day("2026-12-19")))
        assertEquals(day("2026-12-14"), weekStart(day("2026-12-20")))
        assertEquals(day("2026-12-21"), weekStart(day("2026-12-21")))
    }

    @Test
    fun countsEachGymDayOnce() {
        val sets = listOf(
            entry("2026-12-14", 1), entry("2026-12-14", 2),
            entry("2026-12-16"), entry("2026-12-13"),
        )
        assertEquals(2, visitsInWeek(gymDays(sets), day("2026-12-19")))
    }

    @Test
    fun visitsLeftCoversPartWeeks() {
        // Sat and Sun left this week (2), ten full weeks (40), none on trip day itself.
        assertEquals(42, visitsLeft(emptySet(), day("2026-12-19"), trip, 4))
    }

    @Test
    fun visitsAlreadyMadeThisWeekCountTowardsTheGoal() {
        val days = setOf(day("2027-02-22"), day("2027-02-23"), day("2027-02-24"))
        assertEquals(1, visitsLeft(days, day("2027-02-25"), trip, 4))
        assertEquals(0, visitsLeft(days, trip, trip, 4))
    }

    @Test
    fun last7DaysIncludesTodayAndSixDaysBefore() {
        // Monday the 21st: the window reaches back over the weekend to Tuesday the 15th.
        val today = day("2026-12-21")
        val days = setOf(day("2026-12-14"), day("2026-12-15"), day("2026-12-19"), today)
        assertEquals(3, visitsInLast7Days(days, today))
        assertEquals(0, visitsInLast7Days(emptySet(), today))
    }

    @Test
    fun skierGetsWorseWithFewerVisits() {
        assertEquals(
            listOf(SkiForm.FALLEN, SkiForm.SHAKY, SkiForm.WOBBLY, SkiForm.STEADY, SkiForm.GREAT, SkiForm.GREAT),
            (0..5).map { skiForm(it, goal = 4) },
        )
    }

    @Test
    fun skierFollowsOtherGoals() {
        assertEquals(listOf(SkiForm.FALLEN, SkiForm.GREAT), (0..1).map { skiForm(it, goal = 1) })
        assertEquals(
            listOf(SkiForm.SHAKY, SkiForm.WOBBLY, SkiForm.STEADY, SkiForm.GREAT),
            listOf(3, 4, 6, 7).map { skiForm(it, goal = 7) },
        )
    }
}

package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.CardioExtra
import com.eszter.skiskiski.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class WorkoutCsvTest {
    private val zone = ZoneId.of("Europe/London")

    private val hevy = """
        "title","start_time","end_time","description","exercise_title","superset_id","exercise_notes","set_index","set_type","weight_kg","reps","distance_km","duration_seconds","rpe"
        "Legs, heavy","28 Sept 2026, 18:22","28 Sept 2026, 19:10","","Deadlift (Barbell)",,"",0,"warmup",40,5,,,
        "Legs, heavy","28 Sept 2026, 18:22","28 Sept 2026, 19:10","","Deadlift (Barbell)",,"two
        lines",1,"normal",62.5,5,,,
        "Legs, heavy","28 Sept 2026, 18:22","28 Sept 2026, 19:10","","Stair Machine (Floors)",,"",0,"normal",,,,900,
        "Legs, heavy","not a date","","","Deadlift (Barbell)",,"",0,"normal",40,5,,,
    """.trimIndent()

    @Test
    fun readsAHevyExport() {
        val file = parseWorkoutCsv(hevy, zone)
        assertEquals(3, file.sets.size)
        assertEquals(1, file.skipped.size)
        val top = file.sets[1]
        assertEquals("Deadlift (Barbell)", top.exerciseName)
        assertEquals(day("2026-09-28"), top.day)
        assertEquals(2, top.setNumber)
        assertEquals(62.5, top.weightKg!!, 0.0)
        assertTrue(file.sets[0].warmup)
        assertEquals(900, file.sets[2].seconds)
    }

    @Test
    fun keysAreStableSoASecondImportAddsNothing() {
        val first = parseWorkoutCsv(hevy, zone).sets.map { it.setKey }
        assertEquals(first, parseWorkoutCsv(hevy, zone).sets.map { it.setKey })
        assertEquals(first.size, first.distinct().size)
    }

    @Test
    fun convertsPoundsAndReadsTabs() {
        val text = "exercise_title\tstart_time\tweight_lbs\treps\n" +
            "Bench Press (Barbell)\t2026-10-01 09:00:00\t100\t5\n"
        assertEquals(45.36, parseWorkoutCsv(text, zone).sets.single().weightKg!!, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOtherFiles() {
        parseWorkoutCsv("name,email\na,b\n", zone)
    }

    @Test
    fun aBackupReadsBackTheSame() {
        val exercises = listOf(exercise("Stairs, \"fast\"", ExerciseType.CARDIO))
        val set = entry("2026-12-15", number = 2, seconds = 600, level = 8.0, warmup = true)
        val read = parseWorkoutCsv(writeBackupCsv(exercises, listOf(set), zone), zone).sets.single()
        assertEquals("Stairs, \"fast\"", read.exerciseName)
        assertEquals(set.day, read.day)
        assertEquals(set.loggedAt, read.loggedAt)
        assertEquals(2, read.setNumber)
        assertEquals(600, read.seconds)
        assertEquals(set.setKey, read.setKey)
        assertEquals(ExerciseType.CARDIO, read.type)
        assertTrue(read.warmup)
        assertNull(read.weightKg)
    }

    @Test
    fun aBackupKeepsBothSidesOfAPerSideExercise() {
        val exercises = listOf(exercise("Lunge", ExerciseType.OPTIONAL_WEIGHT, perSide = true))
        val set = entry("2026-12-15", reps = 10, repsRight = 8)
        val read = parseWorkoutCsv(writeBackupCsv(exercises, listOf(set), zone), zone).sets.single()
        assertEquals(10, read.reps)
        assertEquals(8, read.repsRight)
        assertEquals(true, read.perSide)

        val (added, entries) = buildImport(listOf(read), mapOf("Lunge" to Choice.AddNew))
        assertTrue(added.single().perSide)
        assertEquals(8, entries.single().repsRight)
    }

    @Test
    fun aBackupKeepsCaloriesAndFloors() {
        val exercises = listOf(exercise("Stairs", ExerciseType.CARDIO).copy(extra = CardioExtra.FLOORS))
        val set = entry("2026-12-15", seconds = 600, calories = 120, floors = 40)
        val read = parseWorkoutCsv(writeBackupCsv(exercises, listOf(set), zone), zone).sets
        val (added, entries) = buildImport(read, mapOf("Stairs" to Choice.AddNew))
        assertEquals(CardioExtra.FLOORS, added.single().extra)
        assertEquals(120, entries.single().calories)
        assertEquals(40, entries.single().floors)
    }

    @Test
    fun olderBackupsAndHevyFilesHaveNoRightSide() {
        val read = parseWorkoutCsv(hevy, zone).sets.first()
        assertNull(read.repsRight)
        assertNull(read.perSide)
    }

    @Test
    fun matchesHevyNamesToExercises() {
        val names = listOf("Deadlift", "Stairclimb", "Horizontal leg press", "Triceps rope pulldown", "Lateral raise with lunge")
        val exercises = names.mapIndexed { i, name -> exercise(name, id = i + 1L) }
        fun match(name: String) = suggestMatch(name, exercises)?.name
        assertEquals("Deadlift", match("Deadlift (Barbell)"))
        assertNull(match("Deadlift (Dumbbell)"))
        assertEquals("Stairclimb", match("Stair Machine (Floors)"))
        assertEquals("Horizontal leg press", match("Leg Press Horizontal (Machine)"))
        assertEquals("Triceps rope pulldown", match("Tricep Rope Pushdown"))
        assertEquals("Lateral raise with lunge", match("Lunge (Dumbbell)"))
        assertNull(match("Cable Crunch"))
    }

    @Test
    fun buildsNewExercisesForUnmatchedNames() {
        val sets = parseWorkoutCsv(hevy, zone).sets
        val (added, entries) = buildImport(
            sets,
            mapOf("Deadlift (Barbell)" to Choice.Existing(7), "Stair Machine (Floors)" to Choice.AddNew),
        )
        assertEquals(ExerciseType.CARDIO, added.single().type)
        assertEquals(listOf(7L, 7L, -1L), entries.map { it.exerciseId })
        assertEquals(0, buildImport(sets, emptyMap()).second.size)
    }
}

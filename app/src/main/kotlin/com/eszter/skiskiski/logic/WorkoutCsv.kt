package com.eszter.skiskiski.logic

import com.eszter.skiskiski.data.CardioExtra
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** A set read from a file. [type] and [freeWeight] are only in this app's own backups. */
data class ImportedSet(
    val exerciseName: String,
    val day: Long,
    val loggedAt: Long,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val repsRight: Int?,
    val seconds: Int?,
    val level: Double?,
    val warmup: Boolean,
    val setKey: String,
    val type: ExerciseType? = null,
    val freeWeight: Boolean? = null,
    val perSide: Boolean? = null,
    val calories: Int? = null,
    val floors: Int? = null,
    val extra: CardioExtra? = null,
)

/** [skipped] says why each unreadable row was left out. */
data class ParsedFile(val sets: List<ImportedSet>, val skipped: List<String>)

private const val KG_PER_LB = 0.45359237

private val timeFormats = listOf(
    "d MMM yyyy, HH:mm",
    "d MMM yyyy, HH:mm:ss",
    "MMM d, yyyy, h:mm a",
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd HH:mm",
).map { DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.US) }

private val backupTimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

private fun parseTime(text: String, zone: ZoneId): LocalDateTime? {
    val value = text.trim().replace("Sept ", "Sep ")
    timeFormats.forEach { format ->
        runCatching { return LocalDateTime.parse(value, format) }
    }
    runCatching { return OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDateTime() }
    return runCatching { LocalDateTime.parse(value) }.getOrNull()
}

/** Splits CSV or tab-separated text into rows of fields, allowing quoted commas and newlines. */
internal fun splitCsv(text: String): List<List<String>> {
    val body = text.removePrefix("\uFEFF")
    val separator = if (body.lineSequence().firstOrNull()?.contains('\t') == true) '\t' else ','
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0

    fun endRow() {
        row.add(field.toString())
        field.clear()
        if (row.any { it.isNotBlank() }) rows.add(row)
        row = mutableListOf()
    }

    while (i < body.length) {
        val c = body[i]
        when {
            quoted && c == '"' && body.getOrNull(i + 1) == '"' -> {
                field.append('"')
                i++
            }
            quoted && c == '"' -> quoted = false
            quoted -> field.append(c)
            c == '"' && field.isEmpty() -> quoted = true
            c == separator -> {
                row.add(field.toString())
                field.clear()
            }
            c == '\n' -> endRow()
            c == '\r' -> Unit
            else -> field.append(c)
        }
        i++
    }
    endRow()
    return rows
}

/**
 * Reads a Hevy export or this app's own backup. Columns are found by their header names.
 * Throws [IllegalArgumentException] if the file is not a workout export at all.
 */
fun parseWorkoutCsv(text: String, zone: ZoneId): ParsedFile {
    val rows = splitCsv(text)
    val header = rows.firstOrNull().orEmpty().map { it.trim().lowercase() }
    require("exercise_title" in header && "start_time" in header) {
        "This doesn't look like a workout export. It needs exercise_title and start_time columns."
    }

    val skipped = mutableListOf<String>()
    val seen = HashMap<String, Int>()
    val sets = rows.drop(1).mapIndexedNotNull { index, row ->
        fun cell(name: String): String =
            header.indexOf(name).let { if (it < 0) "" else row.getOrNull(it).orEmpty().trim() }

        fun skip(why: String): ImportedSet? {
            skipped.add("Row ${index + 2}: $why")
            return null
        }

        var badNumber: String? = null
        fun number(name: String): Double? {
            val value = cell(name)
            if (value.isEmpty()) return null
            return value.replace(',', '.').toDoubleOrNull() ?: null.also { badNumber = name }
        }

        val name = cell("exercise_title")
        if (name.isEmpty()) return@mapIndexedNotNull skip("no exercise name")
        val time = parseTime(cell("start_time"), zone)
            ?: return@mapIndexedNotNull skip("can't read the date \"${cell("start_time")}\"")

        val weight = number("weight_kg")
            ?: number("weight_lbs")?.let { (it * KG_PER_LB * 100).roundToLong() / 100.0 }
        val reps = number("reps")?.roundToInt()
        val repsRight = number("reps_right")?.roundToInt()
        val seconds = number("duration_seconds")?.roundToInt()
        val level = number("level")
        val calories = number("calories")?.roundToInt()
        val floors = number("floors")?.roundToInt()
        badNumber?.let { return@mapIndexedNotNull skip("can't read $it") }

        val setIndex = number("set_index")?.roundToInt() ?: 0
        val ownKey = cell("set_key")
        val key = ownKey.ifEmpty {
            val base = "hevy|$time|$name|$setIndex"
            val occurrence = seen.merge(base, 1, Int::plus)!!
            "$base|$occurrence"
        }

        ImportedSet(
            exerciseName = name,
            day = runCatching { LocalDate.parse(cell("day")).toEpochDay() }
                .getOrDefault(time.toLocalDate().toEpochDay()),
            loggedAt = cell("logged_at").toLongOrNull()
                ?: time.atZone(zone).toInstant().toEpochMilli(),
            setNumber = setIndex + 1,
            weightKg = weight,
            reps = reps,
            repsRight = repsRight,
            seconds = seconds,
            level = level,
            warmup = cell("set_type").equals("warmup", ignoreCase = true),
            setKey = key,
            type = ExerciseType.entries.find { it.name == cell("exercise_type") },
            freeWeight = cell("exercise_free_weight").toBooleanStrictOrNull(),
            perSide = cell("exercise_per_side").toBooleanStrictOrNull(),
            calories = calories,
            floors = floors,
            extra = CardioExtra.entries.find { it.name == cell("exercise_extra") },
        )
    }

    // Hevy restarts its numbering for each block of an exercise, so number each day's sets here.
    val hevy = sets.filter { it.setKey.startsWith("hevy|") }
        .groupBy { it.exerciseName to it.day }
        .flatMap { (_, group) ->
            group.sortedWith(compareBy({ it.loggedAt }, { it.setNumber }))
                .mapIndexed { i, set -> set.copy(setNumber = i + 1) }
        }
    return ParsedFile(hevy + sets.filterNot { it.setKey.startsWith("hevy|") }, skipped)
}

private fun csvRow(vararg fields: Any?): String =
    fields.joinToString(",") { "\"" + (it?.toString() ?: "").replace("\"", "\"\"") + "\"" }

/** Every saved set, in a form [parseWorkoutCsv] reads back. */
fun writeBackupCsv(exercises: List<Exercise>, sets: List<SetEntry>, zone: ZoneId): String {
    val byId = exercises.associateBy { it.id }
    val lines = mutableListOf(
        csvRow(
            "start_time", "exercise_title", "set_index", "set_type", "weight_kg", "reps",
            "duration_seconds", "level", "day", "logged_at", "set_key", "exercise_type",
            "exercise_free_weight", "reps_right", "exercise_per_side", "calories", "floors", "exercise_extra",
        ),
    )
    sets.sortedWith(compareBy({ it.day }, { it.loggedAt }, { it.setNumber })).forEach { set ->
        val exercise = byId[set.exerciseId] ?: return@forEach
        lines.add(
            csvRow(
                Instant.ofEpochMilli(set.loggedAt).atZone(zone).format(backupTimeFormat),
                exercise.name,
                set.setNumber - 1,
                if (set.warmup) "warmup" else "normal",
                set.weightKg,
                set.reps,
                set.seconds,
                set.level,
                LocalDate.ofEpochDay(set.day),
                set.loggedAt,
                set.setKey,
                exercise.type.name,
                exercise.freeWeight,
                set.repsRight,
                exercise.perSide,
                set.calories,
                set.floors,
                exercise.extra.name,
            ),
        )
    }
    return lines.joinToString("\n", postfix = "\n")
}

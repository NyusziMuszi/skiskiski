package com.eszter.skiskiski.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.CardioExtra
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.SetRow
import com.eszter.skiskiski.logic.formatNumber
import com.eszter.skiskiski.logic.previousVisit
import com.eszter.skiskiski.logic.relativeDay
import com.eszter.skiskiski.logic.setRows
import com.eszter.skiskiski.logic.setSummary
import kotlin.math.roundToInt

/** What a row's fields show. Text, so that half-typed numbers like "42." survive. */
private data class Values(
    val weight: String,
    val reps: String,
    /** Only used by per-side exercises, where [reps] is the left. */
    val repsRight: String,
    val minutes: String,
    val level: String,
    /** Calories or floors, for a cardio exercise that logs one of them. */
    val extra: String,
    val warmup: Boolean,
)

private fun SetRow.values(exercise: Exercise) = Values(
    weight = weightKg?.let(::formatNumber).orEmpty(),
    reps = reps?.toString().orEmpty(),
    repsRight = repsRight?.toString().orEmpty(),
    minutes = seconds?.let { formatNumber(it / 60.0) }.orEmpty(),
    level = level?.let(::formatNumber).orEmpty(),
    // The result of a session, not a target, so it is never pre-filled from last time.
    extra = when (exercise.extra) {
        CardioExtra.NONE -> null
        CardioExtra.CALORIES -> done?.calories
        CardioExtra.FLOORS -> done?.floors
    }?.toString().orEmpty(),
    warmup = warmup,
)

private fun String.number(): Double? = replace(',', '.').toDoubleOrNull()

private fun Values.repsNumber() = reps.number()?.roundToInt()

private fun Values.repsRightNumber() = repsRight.number()?.roundToInt()

private fun Values.extraNumber() = extra.number()?.roundToInt()

private fun Values.secondsNumber() = minutes.number()?.let { (it * 60).roundToInt() }

/** Whether there is enough filled in to save the set. */
private fun Values.complete(exercise: Exercise): Boolean {
    val reps = (repsNumber() ?: 0) > 0 && (!exercise.perSide || (repsRightNumber() ?: 0) > 0)
    return when (exercise.type) {
        ExerciseType.CARDIO -> (secondsNumber() ?: 0) > 0
        ExerciseType.WEIGHT -> weight.number() != null && reps
        ExerciseType.OPTIONAL_WEIGHT, ExerciseType.REPS_ONLY -> reps
    }
}

private fun SetEntry.with(values: Values, exercise: Exercise) =
    if (exercise.type == ExerciseType.CARDIO) {
        copy(
            seconds = values.secondsNumber(),
            level = values.level.number(),
            // A number this exercise no longer logs is kept, not wiped.
            calories = if (exercise.extra == CardioExtra.CALORIES) values.extraNumber() else calories,
            floors = if (exercise.extra == CardioExtra.FLOORS) values.extraNumber() else floors,
        )
    } else {
        // A weight pre-filled from older history must not be saved unseen.
        val weight = values.weight.number().takeIf { exercise.type != ExerciseType.REPS_ONLY }
        copy(
            weightKg = weight,
            reps = values.repsNumber(),
            repsRight = values.repsRightNumber().takeIf { exercise.perSide },
            warmup = values.warmup,
        )
    }

/** A small caption above a field, for rows too crowded for one header row to line up with. */
@Composable
private fun Captioned(caption: String, colour: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(caption, style = MaterialTheme.typography.labelLarge, color = colour)
        content()
    }
}

/** A label to the left of a field. The labels share one width, so stacked fields line up. */
@Composable
private fun Labelled(label: String, colour: Color, field: @Composable (Modifier) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(72.dp), colour, style = MaterialTheme.typography.labelLarge)
        field(Modifier.weight(1f))
    }
}

/**
 * One row per set, pre-filled from last time. Ticking a set saves it there and then, so there is
 * no workout to finish.
 */
@Composable
fun ExerciseScreen(
    exercise: Exercise,
    history: List<SetEntry>,
    day: Long,
    today: Long,
    onAdd: (SetEntry) -> Unit,
    onUpdate: (SetEntry) -> Unit,
    onDelete: (SetEntry) -> Unit,
    onBack: () -> Unit,
    onChart: () -> Unit,
    onEdit: () -> Unit,
) {
    val cardio = exercise.type == ExerciseType.CARDIO
    val weighted = !cardio && exercise.type != ExerciseType.REPS_ONLY
    // Left and right reps don't fit beside the weight in one row, so each set takes two lines.
    val sided = exercise.perSide && !cardio
    // Nor does a third cardio number.
    val extraName = when (exercise.extra) {
        CardioExtra.NONE -> null
        CardioExtra.CALORIES -> "calories"
        CardioExtra.FLOORS -> "floors"
    }.takeIf { cardio }
    var rowCount by rememberSaveable { mutableStateOf<Int?>(null) }
    val rows = setRows(exercise, history, day, rowCount)

    // Rows changed by hand. They take priority over the pre-filled or saved values.
    val edits = remember { mutableStateMapOf<Int, Values>() }
    fun shown(row: SetRow) = edits[row.number] ?: row.values(exercise)

    // Rows ticked but not yet read back, so a double tap can't save a set twice.
    val saving = remember { HashSet<Int>() }
    LaunchedEffect(history) { saving.clear() }

    val extras = LocalExtraColors.current
    val haptics = LocalHapticFeedback.current
    val focus = LocalFocusManager.current

    fun save(row: SetRow, values: Values) {
        if (!values.complete(exercise) || !saving.add(row.number)) return
        edits[row.number] = values
        val blank = SetEntry(
            exerciseId = exercise.id,
            day = day,
            loggedAt = System.currentTimeMillis(),
            setNumber = row.number,
            setKey = "",
        )
        onAdd(blank.with(values, exercise))
    }

    fun toggle(row: SetRow) {
        focus.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (row.done != null) {
            edits[row.number] = shown(row)
            saving.remove(row.number)
            onDelete(row.done)
        } else {
            save(row, shown(row))
        }
    }

    fun change(row: SetRow, new: Values) {
        val old = shown(row)
        edits[row.number] = new
        row.done?.let { onUpdate(it.with(new, exercise)) }

        // Later unticked sets that matched this one's weight or level follow it.
        rows.filter { it.number > row.number && it.done == null }.forEach { later ->
            val values = shown(later)
            if (values.warmup != old.warmup) return@forEach
            var next = values
            if (new.weight != old.weight && values.weight == old.weight) next = next.copy(weight = new.weight)
            if (new.level != old.level && values.level == old.level) next = next.copy(level = new.level)
            if (next != values) edits[later.number] = next
        }
    }

    fun step(text: String, by: Double): String = formatNumber(maxOf((text.number() ?: 0.0) + by, 0.0))

    // An odd number of dots, like the tick itself, so that the tick is in the middle.
    val tickSize = dotSpan(19)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(exercise.name, onBack) {
            IconAction(DotIcons.progress, "Progress chart", onChart)
            IconAction(DotIcons.edit, "Edit exercise", onEdit)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (day != today) {
                // Inverted, so it isn't missed: these sets won't count as today's.
                Text(
                    "Logging for ${relativeDay(day, today)}",
                    Modifier.clip(AppCorner).background(extras.ink)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val last = previousVisit(history, day)
            Text(
                if (last.isEmpty()) "First time: fill in your numbers, then tick each set."
                else "Last time (${relativeDay(last.first().day, today).replace("Yesterday", "yesterday")}): " +
                    setSummary(exercise.type, last),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!sided && extraName == null) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val style = MaterialTheme.typography.labelLarge
                val colour = MaterialTheme.colorScheme.onSurfaceVariant
                Text("Set", Modifier.width(32.dp), colour, textAlign = TextAlign.Center, style = style)
                if (cardio || weighted) {
                    Text(if (cardio) "minutes" else "kg", Modifier.weight(1f), colour, textAlign = TextAlign.Center, style = style)
                }
                Text(if (cardio) "level" else "reps", Modifier.weight(1f), colour, textAlign = TextAlign.Center, style = style)
                Spacer(Modifier.width(tickSize))
            }

            // Warm-ups show as "W" and don't use up a set number.
            var workingSets = 0
            rows.forEach { row ->
                val values = shown(row)
                val ticked = row.done != null
                val label = if (values.warmup) "W" else (++workingSets).toString()
                // Darker on a ticked row, so the captions stand out from its dots.
                val captionColour =
                    if (ticked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    Modifier.fillMaxWidth().clip(AppCorner)
                        .then(
                            if (ticked) Modifier.background(extras.ticked).faintDots(MaterialTheme.colorScheme.onSurface)
                            else Modifier,
                        )
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Beside the first field, however many lines the set takes.
                    Column(Modifier.align(Alignment.Top)) {
                        // As tall as the caption above a per-side set's first field.
                        if (sided) Text("", style = MaterialTheme.typography.labelLarge)
                        Box(Modifier.height(StepperHeight), contentAlignment = Alignment.Center) {
                            Box(
                                // Filled in on a ticked row, to keep the dots away from the number.
                                Modifier.onMatrix().size(dotSpan(dottedSquare.width)).clip(AppCorner)
                                    .then(if (ticked) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
                                    .clickable(enabled = !cardio) { change(row, values.copy(warmup = !values.warmup)) }
                                    .semantics {
                                        contentDescription = if (values.warmup) "Warm-up set" else "Set $label"
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (values.warmup) {
                                    DotPicture(dottedSquare, SolidColor(MaterialTheme.colorScheme.onSurface))
                                }
                                Text(
                                    label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    if (cardio && extraName != null) {
                        val size = if (exercise.extra == CardioExtra.CALORIES) 10.0 else 1.0
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Labelled("minutes", captionColour) {
                                NumberStepper(
                                    values.minutes, "minutes",
                                    { change(row, values.copy(minutes = it)) },
                                    { change(row, values.copy(minutes = step(values.minutes, it.toDouble()))) },
                                    it,
                                )
                            }
                            Labelled("level", captionColour) {
                                NumberStepper(
                                    values.level, "level",
                                    { change(row, values.copy(level = it)) },
                                    { change(row, values.copy(level = step(values.level, it.toDouble()))) },
                                    it,
                                )
                            }
                            Labelled(extraName, captionColour) {
                                NumberStepper(
                                    values.extra, extraName,
                                    { change(row, values.copy(extra = it)) },
                                    { change(row, values.copy(extra = step(values.extra, it * size))) },
                                    it,
                                )
                            }
                        }
                    } else if (cardio) {
                        NumberStepper(
                            values.minutes, "minutes",
                            { change(row, values.copy(minutes = it)) },
                            { change(row, values.copy(minutes = step(values.minutes, it.toDouble()))) },
                            Modifier.weight(1f),
                        )
                        NumberStepper(
                            values.level, "level",
                            { change(row, values.copy(level = it)) },
                            { change(row, values.copy(level = step(values.level, it.toDouble()))) },
                            Modifier.weight(1f),
                        )
                    } else if (sided) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (weighted) {
                                Captioned("kg", captionColour, Modifier.fillMaxWidth()) {
                                    NumberStepper(
                                        values.weight, "weight",
                                        { change(row, values.copy(weight = it)) },
                                        { change(row, values.copy(weight = step(values.weight, it * exercise.stepKg))) },
                                        Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Captioned("left reps", captionColour, Modifier.weight(1f)) {
                                    NumberStepper(
                                        values.reps, "left reps",
                                        { change(row, values.copy(reps = it)) },
                                        { change(row, values.copy(reps = step(values.reps, it.toDouble()))) },
                                        Modifier.fillMaxWidth(),
                                    )
                                }
                                Captioned("right reps", captionColour, Modifier.weight(1f)) {
                                    NumberStepper(
                                        values.repsRight, "right reps",
                                        { change(row, values.copy(repsRight = it)) },
                                        { change(row, values.copy(repsRight = step(values.repsRight, it.toDouble()))) },
                                        Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    } else {
                        if (weighted) {
                            NumberStepper(
                                values.weight, "weight",
                                { change(row, values.copy(weight = it)) },
                                { change(row, values.copy(weight = step(values.weight, it * exercise.stepKg))) },
                                Modifier.weight(1f),
                            )
                        }
                        NumberStepper(
                            values.reps, "reps",
                            { change(row, values.copy(reps = it)) },
                            { change(row, values.copy(reps = step(values.reps, it.toDouble()))) },
                            Modifier.weight(1f),
                        )
                    }
                    OutlinedIconToggleButton(
                        checked = ticked,
                        onCheckedChange = { toggle(row) },
                        enabled = ticked || values.complete(exercise),
                        shape = CircleShape,
                        border = null,
                        modifier = Modifier.size(tickSize).wholeDots()
                            // Keeps the row's dots out of the gap inside the outline.
                            .then(
                                if (ticked) Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                else Modifier,
                            )
                            .dotOutline(
                                when {
                                    ticked -> extras.ink
                                    values.complete(exercise) -> SolidColor(MaterialTheme.colorScheme.outline)
                                    else -> SolidColor(MaterialTheme.colorScheme.outlineVariant)
                                },
                                pill = true,
                                fill = if (ticked) extras.ink else null,
                                how = DotFill.INSET,
                            ),
                        colors = IconButtonDefaults.outlinedIconToggleButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                            checkedContainerColor = Color.Transparent,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        DotIcon(
                            DotIcons.check,
                            description = if (ticked) "Saved. Tap to undo" else "Save set",
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlainButton(onClick = { rowCount = rows.size + 1 }) { Text("Add set") }
                PlainButton(
                    onClick = {
                        edits.remove(rows.size)
                        rowCount = rows.size - 1
                    },
                    enabled = rows.size > 1 && rows.last().done == null,
                ) { Text("Remove set") }
            }

            val remaining = rows.filter { it.done == null && shown(it).complete(exercise) }
            if (remaining.isNotEmpty()) {
                InkButton(
                    onClick = {
                        focus.clearFocus()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        remaining.forEach { save(it, shown(it)) }
                    },
                ) {
                    Text(
                        if (last.isNotEmpty() && edits.isEmpty() && rows.none { it.done != null }) "Same as last time"
                        else if (remaining.size == 1) "Tick the last set" else "Tick ${remaining.size} sets",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (!cardio) {
                Text(
                    "Tap a set number to mark it as a warm-up.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

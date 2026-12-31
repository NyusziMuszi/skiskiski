package com.eszter.skiskiski.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.CardioExtra
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseGroup
import com.eszter.skiskiski.data.ExerciseType
import com.eszter.skiskiski.data.HEAVY_MACHINE_STEP
import com.eszter.skiskiski.data.MACHINE_STEP
import com.eszter.skiskiski.data.group
import com.eszter.skiskiski.logic.formatNumber

private val typeLabels = mapOf(
    ExerciseType.WEIGHT to "Weights",
    ExerciseType.OPTIONAL_WEIGHT to "Optional weight",
    ExerciseType.REPS_ONLY to "Reps only",
    ExerciseType.CARDIO to "Cardio",
)

private val extraLabels = mapOf(
    CardioExtra.NONE to "Nothing else",
    CardioExtra.CALORIES to "Calories",
    CardioExtra.FLOORS to "Floors",
)

private val steps = listOf(1.0, 2.5, MACHINE_STEP, 5.0, HEAVY_MACHINE_STEP, 10.0)

/** [exercise] is null when adding a new one. */
@Composable
fun EditExerciseScreen(
    exercise: Exercise?,
    exercises: List<Exercise>,
    onAdd: (Exercise) -> Unit,
    onUpdate: (List<Exercise>) -> Unit,
    onBack: () -> Unit,
) {
    var name by remember { mutableStateOf(exercise?.name.orEmpty()) }
    var type by remember { mutableStateOf(exercise?.type ?: ExerciseType.WEIGHT) }
    var freeWeight by remember { mutableStateOf(exercise?.freeWeight ?: false) }
    var sets by remember { mutableStateOf(exercise?.defaultSets ?: 3) }
    var reps by remember { mutableStateOf(exercise?.defaultReps ?: 10) }
    var step by remember { mutableStateOf(exercise?.stepKg ?: MACHINE_STEP) }
    var hidden by remember { mutableStateOf(exercise?.hidden ?: false) }
    var perSide by remember { mutableStateOf(exercise?.perSide ?: false) }
    var extra by remember { mutableStateOf(exercise?.extra ?: CardioExtra.NONE) }

    // Names must differ, because restoring a backup matches on them.
    val taken = exercises.any { it.id != exercise?.id && it.name.equals(name.trim(), ignoreCase = true) }

    fun save() {
        val edited = Exercise(
            id = exercise?.id ?: 0,
            name = name.trim(),
            type = type,
            freeWeight = freeWeight,
            position = exercises.find { it.id == exercise?.id }?.position ?: 0,
            defaultSets = if (type == ExerciseType.CARDIO) 1 else sets,
            defaultReps = reps,
            stepKg = step,
            hidden = hidden,
            perSide = perSide && type != ExerciseType.CARDIO,
            extra = if (type == ExerciseType.CARDIO) extra else CardioExtra.NONE,
        )
        when {
            exercise == null -> onAdd(edited)
            // Changing list puts it at the end of the new one.
            edited.group != exercise.group ->
                onUpdate(listOf(edited.copy(position = exercises.maxOf { it.position } + 1)))
            else -> onUpdate(listOf(edited))
        }
        onBack()
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(if (exercise == null) "New exercise" else "Edit exercise", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextBox(
                name,
                { name = it },
                label = "Name",
                error = if (taken) "There's already one with this name" else null,
            )
            SectionLabel("Type")
            Chips(ExerciseType.entries, type, { typeLabels.getValue(it) }) { type = it }
            // Cardio has its own list, so there is nothing to choose.
            if (type != ExerciseType.CARDIO) {
                SectionLabel("List")
                Chips(listOf(false, true), freeWeight, {
                    (if (it) ExerciseGroup.FREE_WEIGHT else ExerciseGroup.MACHINE).title
                }) { freeWeight = it }
            }

            if (type == ExerciseType.CARDIO) {
                SectionLabel("Log as well as minutes and level")
                Chips(CardioExtra.entries, extra, { extraLabels.getValue(it) }) { extra = it }
            }
            if (type != ExerciseType.CARDIO) {
                SectionLabel("Sets to start with")
                Counter(sets, 1..10) { sets = it }
                SectionLabel("Reps to start with")
                Counter(reps, 1..50) { reps = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Count reps for the left and right side separately", Modifier.weight(1f))
                    Switch(checked = perSide, onCheckedChange = { perSide = it })
                }
            }
            if (type == ExerciseType.WEIGHT || type == ExerciseType.OPTIONAL_WEIGHT) {
                SectionLabel("The − and + buttons change the weight by")
                Chips(steps, step, { "${formatNumber(it)} kg" }) { step = it }
            }

            if (exercise != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Hide from the lists (history is kept)", Modifier.weight(1f))
                    Switch(checked = hidden, onCheckedChange = { hidden = it })
                }
            }

            InkButton(
                onClick = ::save,
                enabled = name.isNotBlank() && !taken,
            ) {
                Text("Save", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Counter(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PlainButton(onClick = { onChange(value - 1) }, enabled = value > range.first) {
            Text("−", Modifier.onMatrix(text = true), style = MaterialTheme.typography.headlineSmall)
        }
        Text(value.toString(), Modifier.onMatrix(text = true), style = MaterialTheme.typography.headlineSmall)
        PlainButton(onClick = { onChange(value + 1) }, enabled = value < range.last) {
            Text("+", Modifier.onMatrix(text = true), style = MaterialTheme.typography.headlineSmall)
        }
    }
}

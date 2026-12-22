package com.eszter.skiskiski.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.AppSettings
import com.eszter.skiskiski.data.Exercise
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDate = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)
private const val MS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    exercises: List<Exercise>,
    message: String?,
    onSave: (AppSettings) -> Unit,
    onImport: () -> Unit,
    onBackUp: () -> Unit,
    onExercise: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var name by remember { mutableStateOf(settings.tripName) }
    var picking by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Settings", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("Countdown")
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) onSave(settings.copy(tripName = it.trim()))
                },
                label = { Text("What you're counting down to") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                Text(LocalDate.ofEpochDay(settings.tripDay).format(longDate))
            }

            SectionLabel("Gym visits a week")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { onSave(settings.copy(weeklyGoal = settings.weeklyGoal - 1)) },
                    enabled = settings.weeklyGoal > 1,
                ) { Text("−", style = MaterialTheme.typography.headlineSmall) }
                Text(settings.weeklyGoal.toString(), style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(
                    onClick = { onSave(settings.copy(weeklyGoal = settings.weeklyGoal + 1)) },
                    enabled = settings.weeklyGoal < 7,
                ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
            }

            SectionLabel("Your data")
            Text(
                "It lives only on this phone, and uninstalling the app deletes it. Save a backup now and then.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                Text("Import from Hevy or a backup")
            }
            OutlinedButton(onClick = onBackUp, modifier = Modifier.fillMaxWidth()) {
                Text("Save a backup")
            }
            message?.let { Text(it) }

            SectionLabel("Exercises")
            exercises.forEach { exercise ->
                val where = if (exercise.hidden) "Hidden" else if (exercise.usual) "Usual" else "Sometimes"
                ListCard(exercise.name, where, { onExercise(exercise.id) }, exerciseIcon(exercise))
            }
        }
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = settings.tripDay * MS_PER_DAY)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onSave(settings.copy(tripDay = it / MS_PER_DAY)) }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        ) {
            DatePicker(state)
        }
    }
}

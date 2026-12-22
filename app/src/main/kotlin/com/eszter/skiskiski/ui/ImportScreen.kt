package com.eszter.skiskiski.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.Choice
import com.eszter.skiskiski.logic.ParsedFile
import com.eszter.skiskiski.logic.buildImport
import com.eszter.skiskiski.logic.parseWorkoutCsv
import com.eszter.skiskiski.logic.suggestMatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)

private fun dateText(day: Long) = LocalDate.ofEpochDay(day).format(shortDate)

/**
 * Pick a file, check how its exercise names match, then import. Nothing is saved until the
 * Import button. [onImport] returns how many sets were new.
 */
@Composable
fun ImportScreen(
    exercises: List<Exercise>,
    onImport: suspend (List<Exercise>, List<SetEntry>) -> Int,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<ParsedFile?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val choices = remember { mutableStateMapOf<String, Choice>() }

    fun read(uri: Uri) {
        scope.launch {
            busy = true
            message = null
            file = null
            runCatching {
                withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)!!.bufferedReader()
                        .use { it.readText() }
                    parseWorkoutCsv(text, ZoneId.systemDefault())
                }
            }.onSuccess { parsed ->
                choices.clear()
                parsed.sets.map { it.exerciseName }.distinct().forEach { name ->
                    choices[name] = suggestMatch(name, exercises)?.let { Choice.Existing(it.id) }
                        ?: Choice.AddNew
                }
                file = parsed
            }.onFailure {
                message = it.message ?: "Couldn't read that file."
            }
            busy = false
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) read(uri)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Import", onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "In Hevy: Profile, Settings, Export & Import Data, Export Data, Export Workouts. " +
                        "Then choose that file here. Backups from this app work too.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (busy) "Working…" else "Choose file") }
            }
            message?.let { item { Text(it, style = MaterialTheme.typography.titleMedium) } }

            val parsed = file ?: return@LazyColumn
            if (parsed.skipped.isNotEmpty()) {
                item {
                    Text(
                        "${parsed.skipped.size} rows couldn't be read:\n" +
                            parsed.skipped.take(3).joinToString("\n"),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (parsed.sets.isEmpty()) {
                item { Text("There are no sets in that file.") }
                return@LazyColumn
            }

            val byName = parsed.sets.groupBy { it.exerciseName }
            item {
                val days = parsed.sets.map { it.day }
                Text(
                    "${parsed.sets.size} sets over ${days.distinct().size} days, " +
                        "${dateText(days.min())} to ${dateText(days.max())}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item { SectionLabel("Check these match. Tap one to change it.") }
            items(byName.keys.toList(), key = { it }) { name ->
                val choice = choices[name] ?: Choice.Skip
                var open by remember { mutableStateOf(false) }
                val target = when (choice) {
                    is Choice.Existing -> exercises.find { it.id == choice.exerciseId }?.name.orEmpty()
                    Choice.AddNew -> "Add as new"
                    Choice.Skip -> "Skip"
                }
                Box {
                    ListCard(name, "→ $target · ${byName.getValue(name).size} sets", { open = true })
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        val options = listOf("Add as new" to Choice.AddNew, "Skip" to Choice.Skip) +
                            exercises.map { it.name to Choice.Existing(it.id) }
                        options.forEach { (label, option) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    choices[name] = option
                                    open = false
                                },
                            )
                        }
                    }
                }
            }
            item {
                val (added, entries) = buildImport(parsed.sets, choices)
                InkButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            runCatching { onImport(added, entries) }
                                .onSuccess { count ->
                                    val already = entries.size - count
                                    message = "Added $count sets." +
                                        if (already > 0) " $already were already there." else ""
                                    file = null
                                }
                                .onFailure { message = "Import failed: ${it.message}" }
                            busy = false
                        }
                    },
                    enabled = !busy && entries.isNotEmpty(),
                ) { Text("Import ${entries.size} sets", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

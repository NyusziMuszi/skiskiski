package com.eszter.skiskiski.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.Metric
import com.eszter.skiskiski.logic.Range
import com.eszter.skiskiski.logic.changeText
import com.eszter.skiskiski.logic.formatNumber
import com.eszter.skiskiski.logic.inRange
import com.eszter.skiskiski.logic.metricsFor
import com.eszter.skiskiski.logic.points
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val pointDate = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.UK)

private fun valueText(value: Double, metric: Metric) =
    if (metric == Metric.LEVEL) "level ${formatNumber(value)}" else "${formatNumber(value)} ${metric.unit}"

@Composable
fun ProgressScreen(
    exercises: List<Exercise>,
    sets: List<SetEntry>,
    today: Long,
    range: Range,
    onRange: (Range) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val byExercise = remember(sets) { sets.groupBy { it.exerciseId } }
    val logged = exercises.filter { !it.hidden && byExercise[it.id] != null }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Chips(Range.entries, range, { it.label }, onRange) }
            if (logged.isEmpty()) {
                item {
                    Text(
                        "Charts appear once you've logged something.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(logged, key = { it.id }) { exercise ->
                val history = byExercise.getValue(exercise.id)
                val metric = metricsFor(exercise.type, history).firstOrNull()
                val shown = if (metric == null) emptyList() else inRange(points(history, metric), range, today)
                val subtitle = when {
                    metric == null || shown.isEmpty() -> "Nothing in this period"
                    shown.size == 1 -> "${valueText(shown[0].value, metric)}, one visit so far"
                    else -> "${valueText(shown.last().value, metric)} · ${changeText(shown, metric, today)}"
                }
                ListCard(exercise.name, subtitle, { onOpen(exercise.id) }, exerciseIcon(exercise)) {
                    Sparkline(shown, Modifier.size(width = 72.dp, height = 32.dp))
                }
            }
        }
    }
}

/** One exercise's chart, with every visit listed underneath. */
@Composable
fun ChartScreen(
    exercise: Exercise,
    history: List<SetEntry>,
    today: Long,
    range: Range,
    onRange: (Range) -> Unit,
    onBack: () -> Unit,
) {
    val metrics = metricsFor(exercise.type, history)
    var chosen by rememberSaveable { mutableStateOf<Metric?>(null) }
    val metric = chosen?.takeIf { it in metrics } ?: metrics.firstOrNull()
    val shown = if (metric == null) emptyList() else inRange(points(history, metric), range, today)
    var picked by remember(metric, range) { mutableStateOf<Int?>(null) }
    val selected = picked?.takeIf { it in shown.indices } ?: shown.lastIndex

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(exercise.name, onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (metric == null) {
                item { Text("Nothing logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                return@LazyColumn
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (metrics.size > 1) Chips(metrics, metric, { it.label }) { chosen = it }
                    Chips(Range.entries, range, { it.label }, onRange)
                }
            }
            if (shown.isEmpty()) {
                item { Text("Nothing in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                return@LazyColumn
            }
            item {
                val point = shown[selected]
                Column {
                    Text(valueText(point.value, metric), Modifier.onMatrix(text = true), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        LocalDate.ofEpochDay(point.day).format(pointDate),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    changeText(shown, metric, today)?.let { Text(it, Modifier.padding(top = 4.dp)) }
                }
            }
            item {
                TrendChart(
                    points = shown,
                    selected = selected,
                    onSelect = { picked = it },
                    description = "${exercise.name} ${metric.label.lowercase()} over ${shown.size} visits. " +
                        "The values are listed below.",
                )
            }
            item { SectionLabel("Every visit") }
            items(shown.asReversed(), key = { it.day }) { point ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(LocalDate.ofEpochDay(point.day).format(pointDate), Modifier.weight(1f))
                    Text(valueText(point.value, metric))
                }
            }
        }
    }
}

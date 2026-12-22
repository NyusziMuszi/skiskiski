package com.eszter.skiskiski.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.logic.setSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayTitle = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

/** What was done on one day, in the order it was done. */
@Composable
fun DayScreen(
    day: Long,
    exercises: List<Exercise>,
    sets: List<SetEntry>,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val byId = exercises.associateBy { it.id }
    val done = sets.filter { it.day == day }
        .sortedWith(compareBy({ it.loggedAt }, { it.id }))
        .groupBy { it.exerciseId }
        .entries.toList()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(LocalDate.ofEpochDay(day).format(dayTitle), onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (done.isEmpty()) {
                item {
                    Text("Nothing logged.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(done, key = { it.key }) { (id, entries) ->
                val exercise = byId[id] ?: return@items
                ListCard(
                    exercise.name,
                    setSummary(exercise.type, entries),
                    { onOpen(id) },
                    exerciseIcon(exercise),
                    done = true,
                )
            }
            item {
                InkButton(onAdd) {
                    Text("Add exercise")
                }
            }
        }
    }
}

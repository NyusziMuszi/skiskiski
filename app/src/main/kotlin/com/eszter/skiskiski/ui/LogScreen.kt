package com.eszter.skiskiski.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.data.ExerciseGroup
import com.eszter.skiskiski.data.SetEntry
import com.eszter.skiskiski.data.group
import com.eszter.skiskiski.logic.previousVisit
import com.eszter.skiskiski.logic.relativeDay
import com.eszter.skiskiski.logic.setSummary

/** The exercise list. [day] is today, or a past day being filled in from the calendar. */
@Composable
fun LogScreen(
    exercises: List<Exercise>,
    sets: List<SetEntry>,
    day: Long,
    today: Long,
    onOpen: (Long) -> Unit,
    onAddExercise: () -> Unit,
    onReorder: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val byExercise = remember(sets) { sets.groupBy { it.exerciseId } }
    // Saveable, and kept per screen by MainActivity, so the search survives opening an exercise and coming back.
    var query by rememberSaveable { mutableStateOf("") }
    val search = query.trim()
    val visible = exercises.filter { !it.hidden && it.name.contains(search, ignoreCase = true) }
    val (done, toDo) = visible.partition { exercise ->
        byExercise[exercise.id].orEmpty().any { it.day == day }
    }
    val listState = rememberLazyListState()
    val snow = rememberSnowBank("search", seed = 2)

    fun LazyListScope.section(title: String, list: List<Exercise>, isDone: Boolean = false) {
        if (list.isEmpty()) return
        // Stays under the search box while its group scrolls. Filled in, so cards pass behind it.
        stickyHeader(key = title) {
            GroupHeading(title, Modifier.background(MaterialTheme.colorScheme.background), top = 12.dp)
        }
        items(list, key = { it.id }) { exercise ->
            val history = byExercise[exercise.id].orEmpty()
            val subtitle = if (isDone) {
                setSummary(exercise.type, history.filter { it.day == day })
            } else {
                val last = previousVisit(history, day)
                if (last.isEmpty()) "Not logged yet"
                else "${setSummary(exercise.type, last)} · ${relativeDay(last.first().day, today)}"
            }
            ListCard(exercise.name, subtitle, { onOpen(exercise.id) }, exerciseIcon(exercise), isDone) {
                if (isDone) {
                    DotIcon(
                        DotIcons.check,
                        description = "Done",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    // In a box, so that snow can fall in front of the whole screen.
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // The tab needs no title, the bottom menu says where you are. Opened from a day, it says which.
            if (onBack != null) ScreenHeader(if (day == today) "Log" else "Add to ${relativeDay(day, today)}", onBack)
            // Outside the list, so it stays put while the exercises scroll.
            SearchField(
                query,
                {
                    query = it
                    // Show the matches from the first one, however far down the list was.
                    listState.requestScrollToItem(0)
                },
                "Search exercises",
                snow,
                Modifier.padding(start = 16.dp, top = if (onBack == null) 12.dp else 0.dp, end = 16.dp, bottom = 8.dp),
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (search.isNotEmpty() && visible.isEmpty()) {
                    item(key = "no-match") {
                        Text(
                            "No exercises match \"$search\".",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
                ExerciseGroup.entries.forEach { group ->
                    section(group.title, toDo.filter { it.group == group })
                }
                section(if (day == today) "Done today" else "Done that day", done, isDone = true)
                item(key = "add") {
                    PlainButton(onClick = onAddExercise, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        Text("Add exercise")
                    }
                }
                item(key = "reorder") {
                    PlainButton(onClick = onReorder, modifier = Modifier.fillMaxWidth()) {
                        Text("Reorder exercises")
                    }
                }
            }
        }
        Snowfall(snow, Modifier.matchParentSize())
    }
}

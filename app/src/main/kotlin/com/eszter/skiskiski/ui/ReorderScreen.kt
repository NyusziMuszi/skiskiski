package com.eszter.skiskiski.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.R
import com.eszter.skiskiski.data.Exercise
import com.eszter.skiskiski.logic.moveExercise

/** The Log's two lists with arrows. Each move is saved at once. */
@Composable
fun ReorderScreen(
    exercises: List<Exercise>,
    onUpdate: (List<Exercise>) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Reorder", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Both headings always show, so an empty list can still be moved into.
            listOf(true, false).forEach { usual ->
                GroupHeading(if (usual) "Usual" else "Sometimes")
                exercises.filter { it.usual == usual && !it.hidden }.forEach { exercise ->
                    key(exercise.id) {
                        val up = moveExercise(exercises, exercise.id, -1)
                        val down = moveExercise(exercises, exercise.id, 1)
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(Modifier.background(LocalExtraColors.current.card).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(exercise.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Arrow(R.drawable.ic_up, "Move ${exercise.name} up", up, onUpdate)
                                Arrow(R.drawable.ic_down, "Move ${exercise.name} down", down, onUpdate)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Greyed out when there is nowhere to go. */
@Composable
private fun Arrow(
    @DrawableRes icon: Int,
    description: String,
    changes: List<Exercise>,
    onUpdate: (List<Exercise>) -> Unit,
) {
    IconButton(onClick = { onUpdate(changes) }, enabled = changes.isNotEmpty()) {
        Icon(painterResource(icon), contentDescription = description)
    }
}

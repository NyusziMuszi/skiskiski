package com.eszter.skiskiski

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.eszter.skiskiski.logic.Range
import com.eszter.skiskiski.logic.writeBackupCsv
import com.eszter.skiskiski.ui.AppTheme
import com.eszter.skiskiski.ui.BottomMenu
import com.eszter.skiskiski.ui.BottomMenuItem
import com.eszter.skiskiski.ui.ChartScreen
import com.eszter.skiskiski.ui.DayScreen
import com.eszter.skiskiski.ui.EditExerciseScreen
import com.eszter.skiskiski.ui.ExerciseScreen
import com.eszter.skiskiski.ui.HomeScreen
import com.eszter.skiskiski.ui.ImportScreen
import com.eszter.skiskiski.ui.LogScreen
import com.eszter.skiskiski.ui.MenuSlope
import com.eszter.skiskiski.ui.ProgressScreen
import com.eszter.skiskiski.ui.ReorderScreen
import com.eszter.skiskiski.ui.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

private enum class Tab(val label: String, val icon: Int) {
    Home("Home", R.drawable.ic_home),
    Log("Log", R.drawable.ic_log),
    Progress("Progress", R.drawable.ic_progress),
}

/** In a route, "whatever today is" rather than a date. */
private const val TODAY = -1L

/** A screen opened on top of a tab. Stored as text so it survives the app being paused. */
private data class Route(val name: String, val id: Long = 0, val day: Long = TODAY) {
    override fun toString() = "$name:$id:$day"

    companion object {
        fun parse(text: String): Route {
            val (name, id, day) = text.split(':')
            return Route(name, id.toLong(), day.toLong())
        }
    }
}

class MainActivity : ComponentActivity() {

    /** Refreshed on return, so an app left open overnight moves on to the new day. */
    private var today by mutableLongStateOf(LocalDate.now().toEpochDay())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme { App(today) }
        }
    }

    override fun onResume() {
        super.onResume()
        today = LocalDate.now().toEpochDay()
    }

    /** A handful of screens does not justify a navigation library. */
    @Composable
    private fun App(today: Long) {
        val repository = remember { (application as SkiApp).repository }
        val exercisesOrNull by repository.exercises.collectAsState()
        val setsOrNull by repository.sets.collectAsState()
        val settings by repository.settings.collectAsState()

        var tab by rememberSaveable { mutableStateOf(Tab.Home) }
        var stack by rememberSaveable { mutableStateOf(ArrayList<String>()) }
        var range by rememberSaveable { mutableStateOf(Range.SIX_MONTHS) }
        var backupMessage by remember { mutableStateOf<String?>(null) }
        val screenStates = rememberSaveableStateHolder()
        val scope = rememberCoroutineScope()
        val context = LocalContext.current

        fun open(route: Route) {
            backupMessage = null
            stack = ArrayList(stack + route.toString())
        }

        fun back() {
            val leaving = stack.lastOrNull() ?: return
            screenStates.removeState(leaving)
            stack = ArrayList(stack.dropLast(1))
        }

        val saveBackup = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/csv"),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                backupMessage = runCatching {
                    withContext(Dispatchers.IO) {
                        val csv = writeBackupCsv(
                            repository.exercises.value.orEmpty(),
                            repository.sets.value.orEmpty(),
                            ZoneId.systemDefault(),
                        )
                        context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter()
                            .use { it.write(csv) }
                    }
                    "Backup saved."
                }.getOrElse { "Couldn't save the backup: ${it.message}" }
            }
        }

        BackHandler(enabled = stack.isNotEmpty() || tab != Tab.Home) {
            if (stack.isNotEmpty()) back() else tab = Tab.Home
        }

        Scaffold(
            bottomBar = {
                if (stack.isEmpty()) {
                    BottomMenu(selected = tab.ordinal, count = Tab.entries.size) {
                        Tab.entries.forEach {
                            BottomMenuItem(it.label, it.icon, selected = tab == it, onClick = { tab = it })
                        }
                    }
                }
            },
        ) { bars ->
            // Under the top of the menu, so the screen shows above its slope.
            val overlap = if (stack.isEmpty()) MenuSlope else 0.dp
            val direction = LocalLayoutDirection.current
            val padding = PaddingValues(
                start = bars.calculateStartPadding(direction),
                top = bars.calculateTopPadding(),
                end = bars.calculateEndPadding(direction),
                bottom = (bars.calculateBottomPadding() - overlap).coerceAtLeast(0.dp),
            )
            Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()) {
                // Wait for the database, so nothing flashes up as empty.
                val exercises = exercisesOrNull ?: return@Box
                val sets = setsOrNull ?: return@Box
                if (exercises.isEmpty()) return@Box

                val key = stack.lastOrNull() ?: tab.name
                screenStates.SaveableStateProvider(key) {
                    val route = stack.lastOrNull()?.let(Route::parse)
                    val day = route?.day?.takeIf { it != TODAY } ?: today
                    val exercise = route?.let { r -> exercises.find { it.id == r.id } }

                    when (route?.name) {
                        "exercise" -> if (exercise != null) {
                            ExerciseScreen(
                                exercise = exercise,
                                history = sets.filter { it.exerciseId == exercise.id },
                                day = day,
                                today = today,
                                onAdd = repository::addSet,
                                onUpdate = repository::updateSet,
                                onDelete = repository::deleteSet,
                                onBack = ::back,
                                onChart = { open(Route("chart", exercise.id)) },
                                onEdit = { open(Route("edit", exercise.id)) },
                            )
                        }
                        "chart" -> if (exercise != null) {
                            ChartScreen(
                                exercise = exercise,
                                history = sets.filter { it.exerciseId == exercise.id },
                                today = today,
                                range = range,
                                onRange = { range = it },
                                onBack = ::back,
                            )
                        }
                        "edit" -> EditExerciseScreen(
                            exercise = exercise,
                            exercises = exercises,
                            onAdd = repository::addExercise,
                            onUpdate = repository::updateExercises,
                            onBack = ::back,
                        )
                        "day" -> DayScreen(
                            day = day,
                            exercises = exercises,
                            sets = sets,
                            onOpen = { open(Route("exercise", it, route.day)) },
                            onAdd = { open(Route("log", day = route.day)) },
                            onBack = ::back,
                        )
                        "log" -> LogScreen(
                            exercises = exercises,
                            sets = sets,
                            day = day,
                            today = today,
                            onOpen = { open(Route("exercise", it, route.day)) },
                            onAddExercise = { open(Route("edit")) },
                            onReorder = { open(Route("reorder")) },
                            onBack = ::back,
                        )
                        "reorder" -> ReorderScreen(
                            exercises = exercises,
                            onUpdate = repository::updateExercises,
                            onBack = ::back,
                        )
                        "settings" -> SettingsScreen(
                            settings = settings,
                            exercises = exercises,
                            message = backupMessage,
                            onSave = repository::saveSettings,
                            onImport = { open(Route("import")) },
                            onBackUp = { saveBackup.launch("skiskiski-backup-${LocalDate.now()}.csv") },
                            onExercise = { open(Route("edit", it)) },
                            onBack = ::back,
                        )
                        "import" -> ImportScreen(
                            exercises = exercises,
                            onImport = repository::importSets,
                            onBack = ::back,
                        )
                        else -> when (tab) {
                            Tab.Home -> HomeScreen(
                                sets = sets,
                                settings = settings,
                                today = today,
                                onDay = {
                                    open(Route("day", day = if (it == today) TODAY else it))
                                },
                                onLog = { tab = Tab.Log },
                                onSettings = { open(Route("settings")) },
                            )
                            Tab.Log -> LogScreen(
                                exercises = exercises,
                                sets = sets,
                                day = today,
                                today = today,
                                onOpen = { open(Route("exercise", it)) },
                                onAddExercise = { open(Route("edit")) },
                                onReorder = { open(Route("reorder")) },
                                onBack = null,
                            )
                            Tab.Progress -> ProgressScreen(
                                exercises = exercises,
                                sets = sets,
                                today = today,
                                range = range,
                                onRange = { range = it },
                                onOpen = { open(Route("chart", it)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

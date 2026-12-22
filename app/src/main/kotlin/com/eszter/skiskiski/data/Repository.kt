package com.eszter.skiskiski.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * The one place that reads and writes the database. A few thousand sets fit easily in memory, so
 * the screens get whole lists and do their own filtering.
 */
class Repository(context: Context) {
    private val dao = Room.databaseBuilder(context, AppDatabase::class.java, "skiskiski.db")
        .build()
        .gymDao()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Null until loaded, so screens never mistake "not read yet" for "no history". */
    val exercises: StateFlow<List<Exercise>?> =
        dao.observeExercises().stateIn(scope, SharingStarted.Eagerly, null)

    val sets: StateFlow<List<SetEntry>?> =
        dao.observeSets().stateIn(scope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AppSettings> =
        dao.observeSettings().map { it ?: AppSettings() }
            .stateIn(scope, SharingStarted.Eagerly, AppSettings())

    init {
        scope.launch { dao.seed(starterExercises()) }
    }

    fun addSet(entry: SetEntry) {
        scope.launch { dao.insertSet(entry.copy(setKey = "app|${UUID.randomUUID()}")) }
    }

    fun updateSet(entry: SetEntry) {
        scope.launch { dao.updateSet(entry) }
    }

    fun deleteSet(entry: SetEntry) {
        scope.launch { dao.deleteSet(entry) }
    }

    fun saveSettings(settings: AppSettings) {
        scope.launch { dao.upsertSettings(settings) }
    }

    fun addExercise(exercise: Exercise) {
        scope.launch {
            val end = exercises.value.orEmpty().maxOfOrNull { it.position } ?: 0
            dao.insertExercise(exercise.copy(id = 0, position = end + 1))
        }
    }

    fun updateExercises(changed: List<Exercise>) {
        scope.launch { dao.updateExercises(changed) }
    }

    /** See [GymDao.importSets]. */
    suspend fun importSets(newExercises: List<Exercise>, sets: List<SetEntry>): Int {
        val end = exercises.value.orEmpty().maxOfOrNull { it.position } ?: 0
        return dao.importSets(newExercises.mapIndexed { i, e -> e.copy(position = end + 1 + i) }, sets)
    }
}

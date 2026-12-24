package com.eszter.skiskiski.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

enum class ExerciseType { WEIGHT, OPTIONAL_WEIGHT, REPS_ONLY, CARDIO }

/** A third number a cardio exercise can log, read off the machine's display at the end. */
enum class CardioExtra { NONE, CALORIES, FLOORS }

@Entity(tableName = "exercise")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: ExerciseType,
    /** Listed under "Usual" rather than "Sometimes". */
    val usual: Boolean,
    val position: Int,
    /** Used until there is history to copy. */
    val defaultSets: Int,
    val defaultReps: Int,
    /** How much the − and + buttons change the weight. */
    val stepKg: Double,
    val hidden: Boolean = false,
    /** Reps are logged for the left and right side separately, e.g. a lunge. */
    @ColumnInfo(defaultValue = "0") val perSide: Boolean = false,
    /** Always NONE unless the type is CARDIO. */
    @ColumnInfo(defaultValue = "NONE") val extra: CardioExtra = CardioExtra.NONE,
)

/** One saved set. Any day with at least one of these counts as a gym day. */
@Entity(
    tableName = "set_entry",
    indices = [Index("exerciseId"), Index("day"), Index(value = ["setKey"], unique = true)],
)
data class SetEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    /** The local date as an epoch day. */
    val day: Long,
    val loggedAt: Long,
    /** Counted from 1 within one exercise on one day. */
    val setNumber: Int,
    val weightKg: Double? = null,
    /** For a per-side exercise this is the left side. */
    val reps: Int? = null,
    /** The right side of a per-side exercise. Null for any other. */
    val repsRight: Int? = null,
    val seconds: Int? = null,
    val level: Double? = null,
    /** The machine's own estimate. */
    val calories: Int? = null,
    val floors: Int? = null,
    val warmup: Boolean = false,
    /** Unique per set, so importing or restoring the same file twice adds nothing. */
    val setKey: String,
)

/** A single row (id 1). Missing until something is first changed: [AppSettings()] is the default. */
@Entity(tableName = "settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val tripName: String = "Ski trip",
    val tripDay: Long = LocalDate.of(2027, 2, 28).toEpochDay(),
    val weeklyGoal: Int = 4,
)

@Dao
interface GymDao {
    @Query("SELECT * FROM exercise ORDER BY usual DESC, position, id")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM exercise")
    suspend fun exerciseCount(): Int

    @Insert
    suspend fun insertExercise(exercise: Exercise): Long

    @Update
    suspend fun updateExercises(exercises: List<Exercise>)

    @Query("SELECT * FROM set_entry ORDER BY day, setNumber, id")
    fun observeSets(): Flow<List<SetEntry>>

    /** Returns -1 if a set with the same key is already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSet(entry: SetEntry): Long

    @Update
    suspend fun updateSet(entry: SetEntry)

    @Delete
    suspend fun deleteSet(entry: SetEntry)

    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettings?>

    @Upsert
    suspend fun upsertSettings(settings: AppSettings)

    @Transaction
    suspend fun seed(exercises: List<Exercise>) {
        if (exerciseCount() == 0) exercises.forEach { insertExercise(it) }
    }

    /**
     * Adds any new exercises and then the sets, all or nothing. A set's exerciseId below zero
     * points into [newExercises]: -1 is the first one. Returns how many sets were added.
     */
    @Transaction
    suspend fun importSets(newExercises: List<Exercise>, sets: List<SetEntry>): Int {
        val newIds = newExercises.map { insertExercise(it) }
        return sets.count { set ->
            val id = if (set.exerciseId < 0) newIds[(-set.exerciseId - 1).toInt()] else set.exerciseId
            insertSet(set.copy(exerciseId = id)) != -1L
        }
    }
}

/** Turns the new field on for the two starter exercises, on phones that already have them. */
class AddCardioExtras : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE exercise SET extra = 'CALORIES' WHERE type = 'CARDIO' AND name = 'Elliptical' COLLATE NOCASE")
        db.execSQL("UPDATE exercise SET extra = 'FLOORS' WHERE type = 'CARDIO' AND name = 'Stairclimb' COLLATE NOCASE")
    }
}

/** Version 2 added per-side reps but left them off on phones that already had this starter exercise. */
class TurnOnLungeSides : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE exercise SET perSide = 1 " +
                "WHERE type != 'CARDIO' AND name = 'Lateral raise with lunge' COLLATE NOCASE",
        )
    }
}

/** When a table is added or changed, raise [version] and add an auto-migration. */
@Database(
    entities = [Exercise::class, SetEntry::class, AppSettings::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = AddCardioExtras::class),
        AutoMigration(from = 3, to = 4, spec = TurnOnLungeSides::class),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gymDao(): GymDao
}

package com.example.woutx.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.woutx.data.dao.ExerciseDao
import com.example.woutx.data.dao.ExercisePRDao
import com.example.woutx.data.dao.TemplateDao
import com.example.woutx.data.dao.WorkoutDao
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.ExercisePR
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.WorkoutExercise
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.model.WorkoutTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Exercise::class,
        WorkoutTemplate::class,
        TemplateExercise::class,
        WorkoutSession::class,
        WorkoutExercise::class,
        WorkoutSet::class,
        ExercisePR::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun templateDao(): TemplateDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun exercisePRDao(): ExercisePRDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "woutx_workout_tracker.db"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultExercises(getInstance(context).exerciseDao())
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedDefaultExercises(dao: ExerciseDao) {
            val defaultExercises = listOf(
                Exercise(name = "Barbell Bench Press", category = "Chest", equipment = "Barbell", notes = "Keep upper back tight and feet flat on ground.", isCustom = false),
                Exercise(name = "Incline Dumbbell Press", category = "Chest", equipment = "Dumbbell", notes = "Set bench to 30 degree incline.", isCustom = false),
                Exercise(name = "Cable Chest Fly", category = "Chest", equipment = "Cable", notes = "Focus on squeeze at peak contraction.", isCustom = false),
                Exercise(name = "Lat Pulldown", category = "Back", equipment = "Cable", notes = "Pull down to upper chest level.", isCustom = false),
                Exercise(name = "Barbell Bent-Over Row", category = "Back", equipment = "Barbell", notes = "Maintain neutral spine.", isCustom = false),
                Exercise(name = "Seated Cable Row", category = "Back", equipment = "Cable", notes = "Squeeze shoulder blades together.", isCustom = false),
                Exercise(name = "Overhead Dumbbell Press", category = "Shoulders", equipment = "Dumbbell", notes = "Press overhead without arching lower back.", isCustom = false),
                Exercise(name = "Lateral Dumbbell Raise", category = "Shoulders", equipment = "Dumbbell", notes = "Lead with elbows.", isCustom = false),
                Exercise(name = "Barbell Squat", category = "Legs", equipment = "Barbell", notes = "Squat to parallel or lower.", isCustom = false),
                Exercise(name = "Leg Press", category = "Legs", equipment = "Machine", notes = "Avoid locking out knees.", isCustom = false),
                Exercise(name = "Romanian Deadlift", category = "Legs", equipment = "Barbell", notes = "Hinge at hips, slight bend in knees.", isCustom = false),
                Exercise(name = "Barbell Bicep Curl", category = "Biceps", equipment = "Barbell", notes = "Keep elbows pinned to sides.", isCustom = false),
                Exercise(name = "Incline Dumbbell Curl", category = "Biceps", equipment = "Dumbbell", notes = "Full stretch at bottom.", isCustom = false),
                Exercise(name = "Tricep Rope Pushdown", category = "Triceps", equipment = "Cable", notes = "Extend fully at bottom.", isCustom = false),
                Exercise(name = "Skull Crushers", category = "Triceps", equipment = "Barbell", notes = "Lower bar towards forehead with control.", isCustom = false),
                Exercise(name = "Standing Calf Raise", category = "Calves", equipment = "Machine", notes = "Pause at top and bottom.", isCustom = false),
                Exercise(name = "Hanging Leg Raise", category = "Abs", equipment = "Bodyweight", notes = "Control tilt, avoid swinging.", isCustom = false)
            )
            dao.insertExercises(defaultExercises)
        }

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercise_prs ADD COLUMN maxReps INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN instructions TEXT")
            }
        }
    }
}

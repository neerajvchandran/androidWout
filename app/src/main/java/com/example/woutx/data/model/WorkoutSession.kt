package com.example.woutx.data.model

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SessionStatus {
    IN_PROGRESS,
    COMPLETED
}

@Entity(tableName = "workout_sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null,
    val status: SessionStatus = SessionStatus.IN_PROGRESS,
    val sourceTemplateId: Long? = null,
    val workoutComment: String? = null
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class WorkoutExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val orderIndex: Int,
    val targetMinReps: Int? = null,
    val targetMaxReps: Int? = null,
    val plannedWorkingSets: Int = 3,
    val instructions: String? = null
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExercise::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutExerciseId")]
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val setOrder: Int,
    val weightKg: Double,
    val actualReps: Int,
    val setType: SetType = SetType.WORKING,
    val isCompleted: Boolean = false,
    val comment: String? = null,
    val isPR: Boolean = false,
    val prType: String? = null // e.g. "MAX_WEIGHT", "MAX_VOLUME", "ESTIMATED_1RM"
)

@Entity(tableName = "exercise_prs")
data class ExercisePR(
    @PrimaryKey val exerciseId: Long,
    val maxWeightKg: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val maxReps: Int = 0,
    val maxRepsAtMaxWeight: Int = 0,
    val maxVolumeKg: Double = 0.0,
    val maxEstimated1RM: Double = 0.0,
    val achievedAtTimestamp: Long = System.currentTimeMillis()
)

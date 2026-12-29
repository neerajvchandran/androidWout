package com.example.woutx.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class WorkoutExerciseWithSets(
    @Embedded val workoutExercise: WorkoutExercise,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutExerciseId"
    )
    val sets: List<WorkoutSet>
)

data class SessionWithExercisesAndSets(
    @Embedded val session: WorkoutSession,
    @Relation(
        entity = WorkoutExercise::class,
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val exercises: List<WorkoutExerciseWithSets>
)

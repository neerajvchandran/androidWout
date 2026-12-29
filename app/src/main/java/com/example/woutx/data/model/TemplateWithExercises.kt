package com.example.woutx.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class TemplateExerciseDetail(
    @Embedded val templateExercise: TemplateExercise,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "id"
    )
    val exercise: Exercise
)

data class TemplateWithExercises(
    @Embedded val template: WorkoutTemplate,
    @Relation(
        entity = TemplateExercise::class,
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val templateExercises: List<TemplateExerciseDetail>
)

package com.example.woutx.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.TemplateWithExercises
import com.example.woutx.data.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    @Transaction
    @Query("SELECT * FROM workout_templates ORDER BY name ASC")
    fun getAllTemplatesWithExercises(): Flow<List<TemplateWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_templates ORDER BY id ASC")
    suspend fun getAllTemplatesWithExercisesOnce(): List<TemplateWithExercises>

    @Transaction
    @Query("SELECT * FROM workout_templates WHERE id = :id")
    suspend fun getTemplateWithExercisesById(id: Long): TemplateWithExercises?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WorkoutTemplate): Long

    @Update
    suspend fun updateTemplate(template: WorkoutTemplate): Int

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplate): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateExercises(exercises: List<TemplateExercise>): List<Long>

    @Query("DELETE FROM template_exercises WHERE templateId = :templateId")
    suspend fun deleteTemplateExercises(templateId: Long): Int

    @Query("SELECT COUNT(*) FROM template_exercises WHERE exerciseId = :exerciseId")
    suspend fun countReferencesToExercise(exerciseId: Long): Int

    @Query("DELETE FROM workout_templates")
    suspend fun clearTemplates(): Int

    @Transaction
    suspend fun saveTemplate(template: WorkoutTemplate, exercises: List<TemplateExercise>): Long {
        val templateId = if (template.id == 0L) {
            insertTemplate(template)
        } else {
            updateTemplate(template)
            template.id
        }
        deleteTemplateExercises(templateId)
        val updatedExercises = exercises.map { it.copy(templateId = templateId) }
        insertTemplateExercises(updatedExercises)
        return templateId
    }
}

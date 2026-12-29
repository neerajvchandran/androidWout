package com.example.woutx.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.woutx.data.model.ExercisePR
import kotlinx.coroutines.flow.Flow

@Dao
interface ExercisePRDao {
    @Query("SELECT * FROM exercise_prs WHERE exerciseId = :exerciseId")
    suspend fun getPRForExercise(exerciseId: Long): ExercisePR?

    @Query("SELECT * FROM exercise_prs WHERE exerciseId = :exerciseId")
    fun getPRForExerciseFlow(exerciseId: Long): Flow<ExercisePR?>

    @Query("SELECT * FROM exercise_prs")
    fun getAllPRs(): Flow<List<ExercisePR>>

    @Query("SELECT * FROM exercise_prs ORDER BY exerciseId ASC")
    suspend fun getAllPRsOnce(): List<ExercisePR>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePR(pr: ExercisePR): Long

    @Query("DELETE FROM exercise_prs")
    suspend fun clearPRs(): Int

    @Query("DELETE FROM exercise_prs WHERE exerciseId = :exerciseId")
    suspend fun deletePRForExercise(exerciseId: Long): Int
}

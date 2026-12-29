package com.example.woutx.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.WorkoutExercise
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startTime DESC LIMIT 1")
    fun getActiveSession(): Flow<SessionWithExercisesAndSets?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): SessionWithExercisesAndSets?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionWithExercisesAndSetsById(id: Long): SessionWithExercisesAndSets?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' ORDER BY startTime DESC")
    fun getAllCompletedSessions(): Flow<List<SessionWithExercisesAndSets>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY id ASC")
    suspend fun getAllSessionsOnce(): List<SessionWithExercisesAndSets>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    @Update
    suspend fun updateSession(session: WorkoutSession): Int

    @Delete
    suspend fun deleteSession(session: WorkoutSession): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(workoutExercise: WorkoutExercise): Long

    @Update
    suspend fun updateWorkoutExercise(workoutExercise: WorkoutExercise): Int

    @Query("SELECT * FROM workout_exercises WHERE id = :workoutExerciseId")
    suspend fun getWorkoutExercise(workoutExerciseId: Long): WorkoutExercise?

    @Query("SELECT we.* FROM workout_exercises we INNER JOIN workout_sets ws ON ws.workoutExerciseId = we.id WHERE ws.id = :setId")
    suspend fun getWorkoutExerciseForSet(setId: Long): WorkoutExercise?

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE exerciseId = :exerciseId")
    suspend fun countReferencesToExercise(exerciseId: Long): Int

    @Query("DELETE FROM workout_exercises WHERE id = :exerciseId")
    suspend fun deleteWorkoutExercise(exerciseId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSet(workoutSet: WorkoutSet): Long

    @Query("SELECT COALESCE(MAX(setOrder), 0) + 1 FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun getNextSetOrder(workoutExerciseId: Long): Int

    @Query("DELETE FROM workout_sessions")
    suspend fun clearSessions(): Int

    @Update
    suspend fun updateWorkoutSet(workoutSet: WorkoutSet): Int

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteWorkoutSet(setId: Long): Int

    @Query("""
        UPDATE workout_sets
        SET isPR = 0, prType = NULL
        WHERE id IN (
            SELECT ws.id
            FROM workout_sets ws
            INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
            INNER JOIN workout_sessions s ON we.sessionId = s.id
            WHERE we.exerciseId = :exerciseId
              AND s.startTime >= :dayStart
              AND s.startTime < :dayEnd
        ) AND id != :keepSetId
    """)
    suspend fun clearPRMarkersForExerciseDay(
        exerciseId: Long,
        dayStart: Long,
        dayEnd: Long,
        keepSetId: Long
    ): Int

    @Transaction
    @Query("""
        SELECT s.* FROM workout_sessions s 
        INNER JOIN workout_exercises e ON s.id = e.sessionId 
        WHERE e.exerciseId = :exerciseId AND s.status = 'COMPLETED' 
        ORDER BY s.startTime DESC
    """)
    fun getSessionsForExercise(exerciseId: Long): Flow<List<SessionWithExercisesAndSets>>

    @Query("""
        SELECT ws.* FROM workout_sets ws 
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id 
        INNER JOIN workout_sessions s ON we.sessionId = s.id 
        WHERE we.exerciseId = :exerciseId AND ws.isCompleted = 1
        ORDER BY s.startTime DESC
    """)
    suspend fun getCompletedSetsForExercise(exerciseId: Long): List<WorkoutSet>
}

package com.example.woutx.data.repository

import com.example.woutx.data.dao.ExerciseDao
import com.example.woutx.data.dao.ExercisePRDao
import com.example.woutx.data.dao.TemplateDao
import com.example.woutx.data.dao.WorkoutDao
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.ExercisePR
import com.example.woutx.data.model.SessionStatus
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.SetType
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.TemplateWithExercises
import com.example.woutx.data.model.WorkoutExercise
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId

data class PRDetectionResult(
    val isPR: Boolean,
    val prType: String?,
    val previousRecordKg: Double,
    val newRecordKg: Double
)

class WorkoutRepository(
    private val exerciseDao: ExerciseDao,
    private val templateDao: TemplateDao,
    private val workoutDao: WorkoutDao,
    private val exercisePRDao: ExercisePRDao
) {
    // Exercises
    fun getAllExercises(): Flow<List<Exercise>> = exerciseDao.getAllExercises()
    fun searchExercises(query: String): Flow<List<Exercise>> = exerciseDao.searchExercises(query)
    suspend fun getExerciseById(id: Long): Exercise? = exerciseDao.getExerciseById(id)
    suspend fun addExercise(exercise: Exercise): Long = exerciseDao.insertExercise(exercise)
    suspend fun updateExercise(exercise: Exercise) = exerciseDao.updateExercise(exercise)
    suspend fun deleteExercise(exercise: Exercise): Boolean {
        if (templateDao.countReferencesToExercise(exercise.id) > 0 ||
            workoutDao.countReferencesToExercise(exercise.id) > 0
        ) return false
        return exerciseDao.deleteExercise(exercise) > 0
    }

    // Templates
    fun getAllTemplates(): Flow<List<TemplateWithExercises>> = templateDao.getAllTemplatesWithExercises()
    suspend fun getTemplateById(id: Long): TemplateWithExercises? = templateDao.getTemplateWithExercisesById(id)
    suspend fun saveTemplate(template: WorkoutTemplate, exercises: List<TemplateExercise>): Long =
        templateDao.saveTemplate(template, exercises)
    suspend fun deleteTemplate(template: WorkoutTemplate) = templateDao.deleteTemplate(template)

    suspend fun duplicateTemplate(templateId: Long): Long {
        val original = templateDao.getTemplateWithExercisesById(templateId) ?: return 0L
        val newTemplate = WorkoutTemplate(name = "${original.template.name} (Copy)", notes = original.template.notes)
        val newExercises = original.templateExercises.map {
            TemplateExercise(
                templateId = 0,
                exerciseId = it.templateExercise.exerciseId,
                orderIndex = it.templateExercise.orderIndex,
                plannedWorkingSets = it.templateExercise.plannedWorkingSets,
                targetMinReps = it.templateExercise.targetMinReps,
                targetMaxReps = it.templateExercise.targetMaxReps,
                instructions = it.templateExercise.instructions
            )
        }
        return templateDao.saveTemplate(newTemplate, newExercises)
    }

    // Active Workout & Sessions
    fun getActiveSession(): Flow<SessionWithExercisesAndSets?> = workoutDao.getActiveSession()

    suspend fun startWorkoutFromTemplate(templateId: Long): Long {
        workoutDao.getActiveSessionOnce()?.let { return it.session.id }
        val template = templateDao.getTemplateWithExercisesById(templateId) ?: return 0L
        val session = WorkoutSession(
            name = template.template.name,
            startTime = System.currentTimeMillis(),
            status = SessionStatus.IN_PROGRESS,
            sourceTemplateId = templateId
        )
        val sessionId = workoutDao.insertSession(session)

        template.templateExercises.sortedBy { it.templateExercise.orderIndex }.forEachIndexed { exerciseIdx, item ->
            val workoutExercise = WorkoutExercise(
                sessionId = sessionId,
                exerciseId = item.exercise.id,
                exerciseName = item.exercise.name,
                orderIndex = exerciseIdx,
                targetMinReps = item.templateExercise.targetMinReps,
                targetMaxReps = item.templateExercise.targetMaxReps,
                plannedWorkingSets = item.templateExercise.plannedWorkingSets,
                instructions = item.templateExercise.instructions
            )
            val exerciseIdInSession = workoutDao.insertWorkoutExercise(workoutExercise)

            // Seed empty sets based on planned working sets
            for (setIdx in 1..item.templateExercise.plannedWorkingSets) {
                workoutDao.insertWorkoutSet(
                    WorkoutSet(
                        workoutExerciseId = exerciseIdInSession,
                        setOrder = setIdx,
                        weightKg = 0.0,
                        actualReps = 0,
                        setType = SetType.WORKING,
                        isCompleted = false
                    )
                )
            }
        }
        return sessionId
    }

    suspend fun startCustomWorkout(name: String = "Custom Workout"): Long {
        workoutDao.getActiveSessionOnce()?.let { return it.session.id }
        val session = WorkoutSession(
            name = name,
            startTime = System.currentTimeMillis(),
            status = SessionStatus.IN_PROGRESS
        )
        return workoutDao.insertSession(session)
    }

    suspend fun addExerciseToWorkout(
        sessionId: Long,
        exercise: Exercise,
        minReps: Int? = 8,
        maxReps: Int? = 12,
        plannedSets: Int = 3
    ): Long {
        val currentSession = workoutDao.getSessionWithExercisesAndSetsById(sessionId)
        val nextOrder = currentSession?.exercises?.size ?: 0

        val workoutExercise = WorkoutExercise(
            sessionId = sessionId,
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            orderIndex = nextOrder,
            targetMinReps = minReps,
            targetMaxReps = maxReps,
            plannedWorkingSets = plannedSets
        )
        val weId = workoutDao.insertWorkoutExercise(workoutExercise)

        for (setIdx in 1..plannedSets) {
            workoutDao.insertWorkoutSet(
                WorkoutSet(
                    workoutExerciseId = weId,
                    setOrder = setIdx,
                    weightKg = 0.0,
                    actualReps = 0,
                    setType = SetType.WORKING,
                    isCompleted = false
                )
            )
        }
        return weId
    }

    suspend fun removeExerciseFromWorkout(workoutExerciseId: Long) {
        val exerciseId = workoutDao.getWorkoutExercise(workoutExerciseId)?.exerciseId
        workoutDao.deleteWorkoutExercise(workoutExerciseId)
        exerciseId?.let { recalculatePR(it) }
    }

    suspend fun moveExerciseInWorkout(workoutExerciseId: Long, direction: Int) {
        val current = workoutDao.getWorkoutExercise(workoutExerciseId) ?: return
        val session = workoutDao.getSessionWithExercisesAndSetsById(current.sessionId) ?: return
        val ordered = session.exercises.map { it.workoutExercise }.sortedBy { it.orderIndex }
        val from = ordered.indexOfFirst { it.id == workoutExerciseId }
        val to = (from + direction).coerceIn(0, ordered.lastIndex)
        if (from < 0 || to == from) return
        val first = ordered[from]
        val second = ordered[to]
        workoutDao.updateWorkoutExercise(first.copy(orderIndex = second.orderIndex))
        workoutDao.updateWorkoutExercise(second.copy(orderIndex = first.orderIndex))
    }

    suspend fun addSetToExercise(
        workoutExerciseId: Long,
        weightKg: Double = 0.0,
        reps: Int = 0,
        setType: SetType = SetType.WORKING
    ): Long {
        val nextOrder = workoutDao.getNextSetOrder(workoutExerciseId)
        return workoutDao.insertWorkoutSet(
            WorkoutSet(
                workoutExerciseId = workoutExerciseId,
                setOrder = nextOrder,
                weightKg = weightKg,
                actualReps = reps,
                setType = setType,
                isCompleted = false
            )
        )
    }

    suspend fun updateWorkoutSet(workoutSet: WorkoutSet, exerciseId: Long): PRDetectionResult? {
        val validWorkingSet = workoutSet.isCompleted &&
            workoutSet.setType.isWorking &&
            workoutSet.weightKg >= 0.0 &&
            workoutSet.actualReps > 0
        if (!validWorkingSet) {
            workoutDao.updateWorkoutSet(workoutSet.copy(isPR = false, prType = null))
            recalculatePR(exerciseId)
            return null
        }

        val previousSets = workoutDao.getCompletedSetsForExercise(exerciseId)
            .filter { it.id != workoutSet.id && it.setType.isWorking }
        val currentPR = exercisePRDao.getPRForExercise(exerciseId)
        val previousMaxWeight = maxOf(
            currentPR?.maxWeightKg ?: 0.0,
            previousSets.maxOfOrNull { it.weightKg } ?: 0.0
        )
        val previousMaxReps = previousSets.maxOfOrNull { it.actualReps } ?: 0
        val isMaxWeightPR = workoutSet.weightKg > previousMaxWeight
        val isMaxRepsPR = workoutSet.actualReps > previousMaxReps
        val isNewRecord = isMaxWeightPR || isMaxRepsPR
        val keepsExistingWeightRecord = workoutSet.isPR &&
            workoutSet.prType.orEmpty().contains("MAX_WEIGHT") &&
            workoutSet.weightKg >= (currentPR?.maxWeightKg ?: 0.0)
        val keepsExistingRepRecord = workoutSet.isPR &&
            workoutSet.prType.orEmpty().contains("MAX_REPS") &&
            workoutSet.actualReps >= maxOf(previousMaxReps, currentPR?.maxReps ?: 0)
        val shouldKeepMarker = isNewRecord || keepsExistingWeightRecord || keepsExistingRepRecord
        val prTypes = buildList {
            if (isMaxWeightPR) add("MAX_WEIGHT")
            if (isMaxRepsPR) add("MAX_REPS")
        }

        val sessionStart = workoutDao.getWorkoutExercise(workoutSet.workoutExerciseId)
            ?.let { workoutDao.getSessionWithExercisesAndSetsById(it.sessionId)?.session?.startTime }
        if (isNewRecord && sessionStart != null) {
            val zone = ZoneId.systemDefault()
            val day = Instant.ofEpochMilli(sessionStart).atZone(zone).toLocalDate()
            val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            workoutDao.clearPRMarkersForExerciseDay(exerciseId, dayStart, dayEnd, workoutSet.id)
        }

        val updatedSet = workoutSet.copy(
            isPR = shouldKeepMarker,
            prType = prTypes.takeIf { it.isNotEmpty() }?.joinToString(",")
                ?: workoutSet.prType.takeIf { shouldKeepMarker }
        )
        workoutDao.updateWorkoutSet(updatedSet)

        recalculatePR(exerciseId)

        if (!isNewRecord || workoutSet.isPR) return null
        return PRDetectionResult(
            isPR = true,
            prType = prTypes.joinToString(","),
            previousRecordKg = previousMaxWeight,
            newRecordKg = workoutSet.weightKg
        )
    }

    suspend fun deleteWorkoutSet(setId: Long) {
        val exerciseId = workoutDao.getWorkoutExerciseForSet(setId)?.exerciseId
        workoutDao.deleteWorkoutSet(setId)
        exerciseId?.let { recalculatePR(it) }
    }

    suspend fun finishWorkout(sessionId: Long, workoutComment: String? = null) {
        val session = workoutDao.getSessionWithExercisesAndSetsById(sessionId)?.session ?: return
        val updatedSession = session.copy(
            endTime = System.currentTimeMillis(),
            status = SessionStatus.COMPLETED,
            workoutComment = workoutComment ?: session.workoutComment
        )
        workoutDao.updateSession(updatedSession)
    }

    suspend fun cancelWorkout(sessionId: Long) {
        val session = workoutDao.getSessionWithExercisesAndSetsById(sessionId)?.session ?: return
        deleteSessionAndRecalculatePRs(session)
    }

    // History
    fun getAllCompletedSessions(): Flow<List<SessionWithExercisesAndSets>> = workoutDao.getAllCompletedSessions()
    suspend fun getSessionById(id: Long): SessionWithExercisesAndSets? = workoutDao.getSessionWithExercisesAndSetsById(id)
    suspend fun updateSessionComment(sessionId: Long, comment: String) {
        val sessionWithSets = workoutDao.getSessionWithExercisesAndSetsById(sessionId) ?: return
        val updated = sessionWithSets.session.copy(workoutComment = comment)
        workoutDao.updateSession(updated)
    }
    suspend fun deleteSession(session: WorkoutSession) = deleteSessionAndRecalculatePRs(session)

    suspend fun deleteSessionAndRecalculatePRs(session: WorkoutSession) {
        val affectedExerciseIds = workoutDao.getSessionWithExercisesAndSetsById(session.id)
            ?.exercises?.map { it.workoutExercise.exerciseId }.orEmpty().distinct()
        workoutDao.deleteSession(session)
        affectedExerciseIds.forEach { recalculatePR(it) }
    }
    fun getSessionsForExercise(exerciseId: Long): Flow<List<SessionWithExercisesAndSets>> =
        workoutDao.getSessionsForExercise(exerciseId)

    // PRs & Progression
    fun getPRForExercise(exerciseId: Long): Flow<ExercisePR?> = exercisePRDao.getPRForExerciseFlow(exerciseId)
    fun getAllPRs(): Flow<List<ExercisePR>> = exercisePRDao.getAllPRs()

    private suspend fun recalculatePR(exerciseId: Long) {
        val sets = workoutDao.getCompletedSetsForExercise(exerciseId)
            .filter { it.setType.isWorking && it.actualReps > 0 }
        if (sets.isEmpty()) {
            exercisePRDao.deletePRForExercise(exerciseId)
            return
        }
        val maxWeight = sets.maxOfOrNull { it.weightKg } ?: 0.0
        val heaviestSets = sets.filter { it.weightKg == maxWeight }
        exercisePRDao.insertOrUpdatePR(
            ExercisePR(
                exerciseId = exerciseId,
                maxWeightKg = maxWeight,
                maxReps = sets.maxOfOrNull { it.actualReps } ?: 0,
                maxRepsAtMaxWeight = heaviestSets.maxOfOrNull { it.actualReps } ?: 0,
                maxVolumeKg = sets.maxOfOrNull { it.weightKg * it.actualReps } ?: 0.0,
                maxEstimated1RM = sets.maxOfOrNull { set ->
                    if (set.weightKg > 0.0) set.weightKg * (1.0 + set.actualReps / 30.0) else 0.0
                } ?: 0.0,
                achievedAtTimestamp = System.currentTimeMillis()
            )
        )
    }
}

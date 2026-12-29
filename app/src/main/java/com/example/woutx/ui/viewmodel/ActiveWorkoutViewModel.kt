package com.example.woutx.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.SetType
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.repository.PRDetectionResult
import com.example.woutx.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

data class ActiveWorkoutUiState(
    val activeSession: SessionWithExercisesAndSets? = null,
    val prBanner: PRDetectionResult? = null,
    val isRestTimerRunning: Boolean = false,
    val restTimerSecondsRemaining: Int = 0,
    val isFinishDialogOpen: Boolean = false
)

class ActiveWorkoutViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {

    val activeSession: StateFlow<SessionWithExercisesAndSets?> = repository.getActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _prBanner = MutableStateFlow<PRDetectionResult?>(null)
    val prBanner: StateFlow<PRDetectionResult?> = _prBanner.asStateFlow()

    private val _restTimerSecondsRemaining = MutableStateFlow(0)
    val restTimerSecondsRemaining: StateFlow<Int> = _restTimerSecondsRemaining.asStateFlow()
    private var restTimerJob: Job? = null

    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            for (remaining in seconds.coerceIn(1, 600) downTo 1) {
                _restTimerSecondsRemaining.value = remaining
                delay(1_000)
            }
            _restTimerSecondsRemaining.value = 0
        }
    }

    fun cancelRestTimer() {
        restTimerJob?.cancel()
        restTimerJob = null
        _restTimerSecondsRemaining.value = 0
    }

    fun dismissPRBanner() {
        _prBanner.value = null
    }

    fun startWorkoutFromTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.startWorkoutFromTemplate(templateId)
        }
    }

    fun startCustomWorkout(name: String = "Custom Workout") {
        viewModelScope.launch {
            repository.startCustomWorkout(name)
        }
    }

    fun addExerciseToWorkout(
        sessionId: Long,
        exercise: Exercise,
        minReps: Int? = 8,
        maxReps: Int? = 12,
        plannedSets: Int = 3
    ) {
        viewModelScope.launch {
            repository.addExerciseToWorkout(sessionId, exercise, minReps, maxReps, plannedSets)
        }
    }

    fun removeExerciseFromWorkout(workoutExerciseId: Long) {
        viewModelScope.launch {
            repository.removeExerciseFromWorkout(workoutExerciseId)
        }
    }

    fun moveExercise(workoutExerciseId: Long, direction: Int) {
        viewModelScope.launch {
            repository.moveExerciseInWorkout(workoutExerciseId, direction)
        }
    }

    fun addSet(workoutExerciseId: Long, currentSetCount: Int) {
        viewModelScope.launch {
            repository.addSetToExercise(
                workoutExerciseId = workoutExerciseId,
                weightKg = 0.0,
                reps = 0,
                setType = SetType.WORKING
            )
        }
    }

    fun updateWorkoutSet(workoutSet: WorkoutSet, exerciseId: Long) {
        viewModelScope.launch {
            val pr = repository.updateWorkoutSet(workoutSet, exerciseId)
            if (pr != null) {
                _prBanner.value = pr
            }
        }
    }

    fun toggleSetCompleted(workoutSet: WorkoutSet, exerciseId: Long) {
        val updated = workoutSet.copy(isCompleted = !workoutSet.isCompleted)
        updateWorkoutSet(updated, exerciseId)
    }

    fun deleteSet(setId: Long) {
        viewModelScope.launch {
            repository.deleteWorkoutSet(setId)
        }
    }

    fun finishWorkout(sessionId: Long, comment: String? = null) {
        viewModelScope.launch {
            repository.finishWorkout(sessionId, comment)
        }
    }

    fun cancelWorkout(sessionId: Long) {
        viewModelScope.launch {
            repository.cancelWorkout(sessionId)
        }
    }
}

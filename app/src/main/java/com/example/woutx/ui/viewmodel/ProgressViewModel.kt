package com.example.woutx.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.model.ExercisePR
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.repository.WorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

class ProgressViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {

    val allPRs: StateFlow<List<ExercisePR>> = repository.getAllPRs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedExerciseId = MutableStateFlow<Long?>(null)
    val selectedExerciseId: StateFlow<Long?> = _selectedExerciseId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val exerciseHistory: StateFlow<List<SessionWithExercisesAndSets>> = _selectedExerciseId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getSessionsForExercise(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectExercise(id: Long?) {
        _selectedExerciseId.value = id
    }
}

package com.example.woutx.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HistoryViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {

    val completedSessions: StateFlow<List<SessionWithExercisesAndSets>> = repository.getAllCompletedSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun updateSessionComment(sessionId: Long, comment: String) {
        viewModelScope.launch {
            repository.updateSessionComment(sessionId, comment)
        }
    }

    fun updateWorkoutSet(workoutSet: WorkoutSet, exerciseId: Long) {
        viewModelScope.launch {
            repository.updateWorkoutSet(workoutSet, exerciseId)
        }
    }

    fun deleteSession(session: WorkoutSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }
}

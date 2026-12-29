package com.example.woutx.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.repository.WorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExerciseViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {

    private val _deleteBlocked = MutableStateFlow(false)
    val deleteBlocked: StateFlow<Boolean> = _deleteBlocked

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val exercises: StateFlow<List<Exercise>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.getAllExercises()
            } else {
                repository.searchExercises(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addExercise(
        name: String,
        category: String,
        equipment: String,
        notes: String?,
        onAdded: ((Exercise) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val exercise = Exercise(
                name = name.trim(),
                category = category.trim(),
                equipment = equipment.trim(),
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                isCustom = true
            )
            val id = repository.addExercise(exercise)
            onAdded?.invoke(exercise.copy(id = id))
        }
    }

    fun updateExercise(exercise: Exercise) {
        viewModelScope.launch {
            repository.updateExercise(exercise)
        }
    }

    fun deleteExercise(exercise: Exercise) {
        viewModelScope.launch {
            _deleteBlocked.value = !repository.deleteExercise(exercise)
        }
    }

    fun dismissDeleteBlocked() {
        _deleteBlocked.value = false
    }
}

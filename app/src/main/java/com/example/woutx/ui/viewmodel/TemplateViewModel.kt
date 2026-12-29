package com.example.woutx.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.TemplateWithExercises
import com.example.woutx.data.model.WorkoutTemplate
import com.example.woutx.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TemplateViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {

    val templates: StateFlow<List<TemplateWithExercises>> = repository.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTemplate(name: String, notes: String?, exercises: List<TemplateExercise>, templateId: Long = 0L) {
        viewModelScope.launch {
            val template = WorkoutTemplate(id = templateId, name = name, notes = notes)
            repository.saveTemplate(template, exercises)
        }
    }

    fun duplicateTemplate(templateId: Long) {
        viewModelScope.launch {
            repository.duplicateTemplate(templateId)
        }
    }

    fun deleteTemplate(template: WorkoutTemplate) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
        }
    }
}

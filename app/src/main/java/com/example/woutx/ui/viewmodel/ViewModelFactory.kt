package com.example.woutx.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.woutx.data.database.AppDatabase
import com.example.woutx.data.repository.LocalDataExportManager
import com.example.woutx.data.repository.WorkoutRepository
import com.example.woutx.data.viewmodel.TemplateViewModel

class ViewModelFactory(private val context: Context) : ViewModelProvider.Factory {

    private val repository: WorkoutRepository by lazy {
        val db = AppDatabase.getInstance(context)
        WorkoutRepository(
            exerciseDao = db.exerciseDao(),
            templateDao = db.templateDao(),
            workoutDao = db.workoutDao(),
            exercisePRDao = db.exercisePRDao()
        )
    }

    private val settingsViewModel: SettingsViewModel by lazy {
        SettingsViewModel(context)
    }

    private val dataManagementViewModel: DataManagementViewModel by lazy {
        DataManagementViewModel(LocalDataExportManager(context.contentResolver, AppDatabase.getInstance(context)))
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ActiveWorkoutViewModel::class.java) -> {
                ActiveWorkoutViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ExerciseViewModel::class.java) -> {
                ExerciseViewModel(repository) as T
            }
            modelClass.isAssignableFrom(TemplateViewModel::class.java) -> {
                TemplateViewModel(repository) as T
            }
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                HistoryViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ProgressViewModel::class.java) -> {
                ProgressViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                settingsViewModel as T
            }
            modelClass.isAssignableFrom(DataManagementViewModel::class.java) -> {
                dataManagementViewModel as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class ${modelClass.name}")
        }
    }
}

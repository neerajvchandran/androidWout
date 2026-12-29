package com.example.woutx.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.woutx.data.repository.LocalDataExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DataManagementViewModel(
    private val exportManager: LocalDataExportManager
) : ViewModel() {
    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun exportBackup(uri: Uri) = runOperation("Backup exported.") { exportManager.exportBackup(uri) }
    fun importBackup(uri: Uri) = runOperation("Backup restored.") { exportManager.importBackup(uri) }
    fun exportCsv(uri: Uri) = runOperation("Workout history CSV exported.") { exportManager.exportHistoryCsv(uri) }
    fun clearWorkoutData() = runOperation("Workout data cleared.") { exportManager.clearWorkoutData() }

    fun dismissMessage() {
        _message.value = null
    }

    private fun runOperation(successMessage: String, operation: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            _message.value = null
            try {
                operation()
                _message.value = successMessage
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _message.value = error.message ?: "The data operation failed."
            } finally {
                _isWorking.value = false
            }
        }
    }
}

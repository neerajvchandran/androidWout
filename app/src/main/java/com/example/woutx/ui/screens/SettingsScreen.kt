package com.example.woutx.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.ui.viewmodel.DataManagementViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.util.WeightUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    dataManagementViewModel: DataManagementViewModel,
    onNavigateBack: () -> Unit
) {
    val unit by settingsViewModel.unit.collectAsState()
    val isDarkTheme by settingsViewModel.isDarkTheme.collectAsState()
    val restTimerSeconds by settingsViewModel.restTimerSeconds.collectAsState()
    val isDataOperationRunning by dataManagementViewModel.isWorking.collectAsState()
    val dataMessage by dataManagementViewModel.message.collectAsState()
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(dataManagementViewModel::exportBackup)
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingImportUri = uri
    }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(dataManagementViewModel::exportCsv)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Weight Unit Preference", fontWeight = FontWeight.Bold, fontSize = 16.sp)

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { settingsViewModel.setUnit(WeightUnit.KG) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = unit == WeightUnit.KG,
                            onClick = { settingsViewModel.setUnit(WeightUnit.KG) }
                        )
                        Text("Kilograms (kg)", fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { settingsViewModel.setUnit(WeightUnit.LBS) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = unit == WeightUnit.LBS,
                            onClick = { settingsViewModel.setUnit(WeightUnit.LBS) }
                        )
                        Text("Pounds (lbs)", fontWeight = FontWeight.Medium)
                    }
                }
            }

            Text("Appearance", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    listOf<Pair<String, Boolean?>>("System" to null, "Light" to false, "Dark" to true).forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { settingsViewModel.setDarkTheme(value) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isDarkTheme == value,
                                onClick = { settingsViewModel.setDarkTheme(value) }
                            )
                            Text(label, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Text("Rest timer", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a default duration for the manual timer in active workouts.", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf<Pair<String, Int?>>("Off" to null, "60 sec" to 60, "90 sec" to 90).forEach { (label, value) ->
                            FilterChip(
                                selected = restTimerSeconds == value,
                                onClick = { settingsViewModel.setRestTimerSeconds(value) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(120, 180, 300).forEach { value ->
                            FilterChip(
                                selected = restTimerSeconds == value,
                                onClick = { settingsViewModel.setRestTimerSeconds(value) },
                                label = { Text("${value / 60} min") }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Data management", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Workout data stays on this device and is not backed up automatically. Export a backup to a location you choose; uninstalling the app can remove local data.", fontSize = 13.sp)
                    Button(
                        enabled = !isDataOperationRunning,
                        onClick = { backupExportLauncher.launch("woutx-backup.json") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export backup") }
                    Button(
                        enabled = !isDataOperationRunning,
                        onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/json")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Import backup") }
                    Button(
                        enabled = !isDataOperationRunning,
                        onClick = { csvExportLauncher.launch("woutx-workout-history.csv") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export workout history CSV") }
                    TextButton(
                        enabled = !isDataOperationRunning,
                        onClick = { showClearDataDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Clear all workout data", color = MaterialTheme.colorScheme.error) }
                }
            }

            Text("About", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("wOutX Workout Tracker", fontWeight = FontWeight.Bold)
                    Text("Offline-first native Android gym workout logger.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Version 1.0.0", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Replace local workout data?") },
            text = { Text("Importing this backup replaces all exercises, templates, workouts, and personal records currently stored on this device.") },
            confirmButton = {
                Button(onClick = {
                    dataManagementViewModel.importBackup(uri)
                    pendingImportUri = null
                }) { Text("Replace data") }
            },
            dismissButton = { TextButton(onClick = { pendingImportUri = null }) { Text("Cancel") } }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear all app data?") },
            text = { Text("This permanently deletes every saved exercise, template, workout, personal record, and preference on this device.") },
            confirmButton = {
                Button(onClick = {
                    dataManagementViewModel.clearWorkoutData()
                    settingsViewModel.resetPreferences()
                    showClearDataDialog = false
                }) { Text("Clear all data") }
            },
            dismissButton = { TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel") } }
        )
    }

    dataMessage?.let { message ->
        AlertDialog(
            onDismissRequest = dataManagementViewModel::dismissMessage,
            title = { Text("Data management") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = dataManagementViewModel::dismissMessage) { Text("OK") } }
        )
    }
}

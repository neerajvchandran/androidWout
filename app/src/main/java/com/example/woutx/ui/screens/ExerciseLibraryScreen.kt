package com.example.woutx.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.data.model.Exercise
import com.example.woutx.ui.viewmodel.ExerciseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    exerciseViewModel: ExerciseViewModel,
    onSelectExercise: ((Exercise) -> Unit)? = null
) {
    val searchQuery by exerciseViewModel.searchQuery.collectAsState()
    val exercises by exerciseViewModel.exercises.collectAsState()
    val deleteBlocked by exerciseViewModel.deleteBlocked.collectAsState()

    var isAddDialogOpen by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Chest") }
    var newEquipment by remember { mutableStateOf("Barbell") }
    var newNotes by remember { mutableStateOf("") }
    var editingExercise by remember { mutableStateOf<Exercise?>(null) }
    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exercise Library", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingExercise = null
                    newName = ""
                    newCategory = "Chest"
                    newEquipment = "Barbell"
                    newNotes = ""
                    isAddDialogOpen = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Exercise")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { exerciseViewModel.updateSearchQuery(it) },
                label = { Text("Search exercises...") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exercises) { exercise ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectExercise?.invoke(exercise) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(exercise.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                if (exercise.isCustom && onSelectExercise == null) {
                                    IconButton(onClick = {
                                        editingExercise = exercise
                                        newName = exercise.name
                                        newCategory = exercise.category
                                        newEquipment = exercise.equipment
                                        newNotes = exercise.notes.orEmpty()
                                        isAddDialogOpen = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit ${exercise.name}")
                                    }
                                    IconButton(onClick = { exerciseToDelete = exercise }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete ${exercise.name}", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = exercise.category,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("•", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = exercise.equipment,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!exercise.notes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(exercise.notes, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (isAddDialogOpen) {
            AlertDialog(
                onDismissRequest = { isAddDialogOpen = false },
                title = { Text(if (editingExercise == null) "Add Custom Exercise" else "Edit Exercise") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Exercise Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            label = { Text("Category (e.g. Chest, Back, Legs)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newEquipment,
                            onValueChange = { newEquipment = it },
                            label = { Text("Equipment (e.g. Barbell, Dumbbell, Cable)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newNotes,
                            onValueChange = { newNotes = it },
                            label = { Text("Notes / Form Instructions (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                val currentExercise = editingExercise
                                if (currentExercise == null) {
                                    exerciseViewModel.addExercise(newName, newCategory, newEquipment, newNotes) { addedExercise ->
                                        onSelectExercise?.invoke(addedExercise)
                                    }
                                } else {
                                    exerciseViewModel.updateExercise(
                                        currentExercise.copy(
                                            name = newName.trim(),
                                            category = newCategory.trim(),
                                            equipment = newEquipment.trim(),
                                            notes = newNotes.trim().takeIf { it.isNotBlank() }
                                        )
                                    )
                                }
                                newName = ""
                                newNotes = ""
                                isAddDialogOpen = false
                            }
                        }
                    ) {
                        Text(if (editingExercise == null) "Add" else "Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isAddDialogOpen = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        exerciseToDelete?.let { exercise ->
            AlertDialog(
                onDismissRequest = { exerciseToDelete = null },
                title = { Text("Delete exercise?") },
                text = { Text("Delete ${exercise.name}? Exercises used by templates or workout history cannot be deleted.") },
                confirmButton = {
                    Button(onClick = {
                        exerciseViewModel.deleteExercise(exercise)
                        exerciseToDelete = null
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { exerciseToDelete = null }) { Text("Cancel") } }
            )
        }
        if (deleteBlocked) {
            AlertDialog(
                onDismissRequest = exerciseViewModel::dismissDeleteBlocked,
                title = { Text("Exercise is in use") },
                text = { Text("Remove this exercise from templates and recorded workouts before deleting it.") },
                confirmButton = { TextButton(onClick = exerciseViewModel::dismissDeleteBlocked) { Text("OK") } }
            )
        }
    }
}

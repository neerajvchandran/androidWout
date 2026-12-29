package com.example.woutx.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.data.model.TemplateWithExercises
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.WorkoutTemplate
import com.example.woutx.ui.viewmodel.ActiveWorkoutViewModel
import com.example.woutx.data.viewmodel.TemplateViewModel
import com.example.woutx.ui.viewmodel.ExerciseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    templateViewModel: TemplateViewModel,
    activeWorkoutViewModel: ActiveWorkoutViewModel,
    exerciseViewModel: ExerciseViewModel,
    onNavigateToActiveWorkout: () -> Unit
) {
    val templates by templateViewModel.templates.collectAsState()
    val exercises by exerciseViewModel.exercises.collectAsState()
    var isCreateDialogOpen by remember { mutableStateOf(false) }
    var isExercisePickerOpen by remember { mutableStateOf(false) }
    var newTemplateName by remember { mutableStateOf("") }
    var newTemplateNotes by remember { mutableStateOf("") }
    var editingTemplateId by remember { mutableStateOf(0L) }
    var templateToDelete by remember { mutableStateOf<WorkoutTemplate?>(null) }
    val selectedTemplateExercises = remember { mutableStateListOf<TemplateExercise>() }
    val validRepRanges = selectedTemplateExercises.all { planned ->
        (planned.targetMinReps == null && planned.targetMaxReps == null) ||
            (planned.targetMinReps != null && planned.targetMaxReps != null && planned.targetMinReps <= planned.targetMaxReps)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workout Routines", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTemplateId = 0L
                    newTemplateName = ""
                    newTemplateNotes = ""
                    selectedTemplateExercises.clear()
                    isCreateDialogOpen = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "New Routine")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            if (templates.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No routine templates found",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap + to create your first workout routine!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(templates) { template ->
                        RoutineCard(
                            template = template,
                            onStart = {
                                activeWorkoutViewModel.startWorkoutFromTemplate(template.template.id)
                                onNavigateToActiveWorkout()
                            },
                            onDuplicate = {
                                templateViewModel.duplicateTemplate(template.template.id)
                            },
                            onEdit = {
                                editingTemplateId = template.template.id
                                newTemplateName = template.template.name
                                newTemplateNotes = template.template.notes.orEmpty()
                                selectedTemplateExercises.clear()
                                selectedTemplateExercises.addAll(template.templateExercises.map { it.templateExercise })
                                isCreateDialogOpen = true
                            },
                            onDelete = {
                                templateToDelete = template.template
                            }
                        )
                    }
                }
            }
        }

        if (isCreateDialogOpen) {
            AlertDialog(
                onDismissRequest = { isCreateDialogOpen = false },
                title = { Text(if (editingTemplateId == 0L) "New Routine Template" else "Edit Routine Template") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTemplateName,
                            onValueChange = { newTemplateName = it },
                            label = { Text("Routine Name (e.g., Push Day)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newTemplateNotes,
                            onValueChange = { newTemplateNotes = it },
                            label = { Text("Notes (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Planned exercises", fontWeight = FontWeight.SemiBold)
                        if (selectedTemplateExercises.isEmpty()) {
                            Text("No exercises added yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(selectedTemplateExercises, key = { it.exerciseId }) { planned ->
                                    val exerciseName = exercises.firstOrNull { it.id == planned.exerciseId }?.name ?: "Exercise ${planned.exerciseId}"
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                        Column(Modifier.fillMaxWidth().padding(8.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(exerciseName, fontWeight = FontWeight.Medium)
                                                Row {
                                                    IconButton(onClick = {
                                                        val index = selectedTemplateExercises.indexOf(planned)
                                                        if (index > 0) {
                                                            val previous = selectedTemplateExercises[index - 1]
                                                            selectedTemplateExercises[index - 1] = planned
                                                            selectedTemplateExercises[index] = previous
                                                        }
                                                    }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move $exerciseName up")
                                                    }
                                                    IconButton(onClick = {
                                                        val index = selectedTemplateExercises.indexOf(planned)
                                                        if (index >= 0 && index < selectedTemplateExercises.lastIndex) {
                                                            val next = selectedTemplateExercises[index + 1]
                                                            selectedTemplateExercises[index + 1] = planned
                                                            selectedTemplateExercises[index] = next
                                                        }
                                                    }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move $exerciseName down")
                                                    }
                                                    IconButton(onClick = { selectedTemplateExercises.remove(planned) }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Remove $exerciseName")
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedTextField(
                                                    value = planned.plannedWorkingSets.toString(),
                                                    onValueChange = { value ->
                                                        val index = selectedTemplateExercises.indexOf(planned)
                                                        if (index >= 0) selectedTemplateExercises[index] = planned.copy(plannedWorkingSets = value.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                                                    },
                                                    label = { Text("Sets") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = planned.targetMinReps?.toString().orEmpty(),
                                                    onValueChange = { value ->
                                                        val index = selectedTemplateExercises.indexOf(planned)
                                                        if (index >= 0) selectedTemplateExercises[index] = planned.copy(targetMinReps = value.toIntOrNull())
                                                    },
                                                    label = { Text("Min reps") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = planned.targetMaxReps?.toString().orEmpty(),
                                                    onValueChange = { value ->
                                                        val index = selectedTemplateExercises.indexOf(planned)
                                                        if (index >= 0) selectedTemplateExercises[index] = planned.copy(targetMaxReps = value.toIntOrNull())
                                                    },
                                                    label = { Text("Max reps") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = planned.instructions.orEmpty(),
                                                onValueChange = { value ->
                                                    val index = selectedTemplateExercises.indexOf(planned)
                                                    if (index >= 0) selectedTemplateExercises[index] = planned.copy(instructions = value.takeIf { it.isNotBlank() })
                                                },
                                                label = { Text("Exercise instructions (optional)") },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { isExercisePickerOpen = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add exercise")
                        }
                        if (!validRepRanges) {
                            Text("Enter both rep targets, with the minimum no greater than the maximum.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = newTemplateName.isNotBlank() && validRepRanges,
                        onClick = {
                            if (newTemplateName.isNotBlank()) {
                                templateViewModel.saveTemplate(
                                    name = newTemplateName.trim(),
                                    notes = newTemplateNotes.trim().takeIf { it.isNotBlank() },
                                    exercises = selectedTemplateExercises.mapIndexed { index, planned -> planned.copy(orderIndex = index) },
                                    templateId = editingTemplateId
                                )
                                newTemplateName = ""
                                newTemplateNotes = ""
                                isCreateDialogOpen = false
                            }
                        }
                    ) {
                        Text(if (editingTemplateId == 0L) "Create" else "Save changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isCreateDialogOpen = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (isExercisePickerOpen) {
            AlertDialog(
                onDismissRequest = { isExercisePickerOpen = false },
                title = { Text("Add exercise") },
                text = {
                    Box(modifier = Modifier.heightIn(max = 480.dp)) {
                        ExerciseLibraryScreen(
                            exerciseViewModel = exerciseViewModel,
                            onSelectExercise = { exercise ->
                                if (selectedTemplateExercises.none { it.exerciseId == exercise.id }) {
                                    selectedTemplateExercises.add(
                                        TemplateExercise(
                                            templateId = editingTemplateId,
                                            exerciseId = exercise.id,
                                            orderIndex = selectedTemplateExercises.size
                                        )
                                    )
                                }
                                isExercisePickerOpen = false
                            }
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { isExercisePickerOpen = false }) { Text("Done") } }
            )
        }

        templateToDelete?.let { template ->
            AlertDialog(
                onDismissRequest = { templateToDelete = null },
                title = { Text("Delete template?") },
                text = { Text("Delete '${template.name}'? Recorded workouts from this template will stay in history.") },
                confirmButton = {
                    Button(onClick = {
                        templateViewModel.deleteTemplate(template)
                        templateToDelete = null
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { templateToDelete = null }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
fun RoutineCard(
    template: TemplateWithExercises,
    onStart: () -> Unit,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(template.template.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit template", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (!template.template.notes.isNullOrBlank()) {
                Text(template.template.notes, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                text = "${template.templateExercises.size} Exercises",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (template.templateExercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    template.templateExercises.sortedBy { it.templateExercise.orderIndex }.forEach { item ->
                        val planned = item.templateExercise
                        val repTarget = if (planned.targetMinReps != null && planned.targetMaxReps != null) {
                            " · ${planned.targetMinReps}–${planned.targetMaxReps} reps"
                        } else ""
                        Text(
                            text = "• ${item.exercise.name} · ${planned.plannedWorkingSets} sets$repTarget",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Workout")
            }
        }
    }
}

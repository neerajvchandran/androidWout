package com.example.woutx.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.RepFeedback
import com.example.woutx.data.model.SetType
import com.example.woutx.data.model.WorkoutExerciseWithSets
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.ui.components.PRCelebrationBanner
import com.example.woutx.ui.components.PRFireBadge
import com.example.woutx.ui.components.RepFeedbackChip
import com.example.woutx.ui.viewmodel.ActiveWorkoutViewModel
import com.example.woutx.ui.viewmodel.ExerciseViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.util.WeightUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    activeWorkoutViewModel: ActiveWorkoutViewModel,
    exerciseViewModel: ExerciseViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateHome: () -> Unit = onNavigateBack
) {
    val activeSession by activeWorkoutViewModel.activeSession.collectAsState()
    val prBanner by activeWorkoutViewModel.prBanner.collectAsState()
    val restSecondsRemaining by activeWorkoutViewModel.restTimerSecondsRemaining.collectAsState()
    val unit by settingsViewModel.unit.collectAsState()
    val restTimerSeconds by settingsViewModel.restTimerSeconds.collectAsState()
    var elapsedSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(activeSession?.session?.id, activeSession?.session?.startTime) {
        val startTime = activeSession?.session?.startTime
        if (startTime == null) {
            elapsedSeconds = 0L
        } else {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - startTime) / 1_000).coerceAtLeast(0)
                delay(1_000)
            }
        }
    }

    var isAddExerciseDialogOpen by remember { mutableStateOf(false) }
    var isFinishDialogOpen by remember { mutableStateOf(false) }
    var workoutComment by remember { mutableStateOf("") }
    var exerciseToConfigure by remember { mutableStateOf<Exercise?>(null) }
    var plannedSetsText by remember { mutableStateOf("3") }
    var minimumRepsText by remember { mutableStateOf("8") }
    var maximumRepsText by remember { mutableStateOf("12") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(activeSession?.session?.name ?: "Active Workout", fontWeight = FontWeight.Bold)
                        if (activeSession != null) {
                            Text(formatElapsedTime(elapsedSeconds), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateHome) {
                        Icon(imageVector = Icons.Default.Home, contentDescription = "Go to Home")
                    }
                    Button(
                        onClick = { isFinishDialogOpen = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Finish")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val session = activeSession
            if (session == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No active workout session", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onNavigateBack) {
                        Text("Return Home")
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // PR Celebration Banner 🔥
                    PRCelebrationBanner(
                        prResult = prBanner,
                        onDismiss = { activeWorkoutViewModel.dismissPRBanner() }
                    )

                    if (restSecondsRemaining > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Rest: ${formatElapsedTime(restSecondsRemaining.toLong())}", fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { activeWorkoutViewModel.cancelRestTimer() }) { Text("Skip rest") }
                        }
                    } else if (restTimerSeconds != null) {
                        TextButton(
                            onClick = { activeWorkoutViewModel.startRestTimer(restTimerSeconds ?: 90) },
                            modifier = Modifier.align(Alignment.End).padding(end = 16.dp)
                        ) { Text("Start ${restTimerSeconds}s rest") }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(session.exercises.sortedBy { it.workoutExercise.orderIndex }) { exerciseWithSets ->
                            ExerciseWorkoutCard(
                                exerciseWithSets = exerciseWithSets,
                                weightUnit = unit,
                                onUpdateSet = { set ->
                                    activeWorkoutViewModel.updateWorkoutSet(set, exerciseWithSets.workoutExercise.exerciseId)
                                },
                                onAddSet = {
                                    activeWorkoutViewModel.addSet(
                                        workoutExerciseId = exerciseWithSets.workoutExercise.id,
                                        currentSetCount = exerciseWithSets.sets.size
                                    )
                                },
                                onDeleteSet = { setId ->
                                    activeWorkoutViewModel.deleteSet(setId)
                                },
                                onDeleteExercise = {
                                    activeWorkoutViewModel.removeExerciseFromWorkout(exerciseWithSets.workoutExercise.id)
                                },
                                onMoveUp = { activeWorkoutViewModel.moveExercise(exerciseWithSets.workoutExercise.id, -1) },
                                onMoveDown = { activeWorkoutViewModel.moveExercise(exerciseWithSets.workoutExercise.id, 1) }
                            )
                        }

                        item {
                            OutlinedButton(
                                onClick = { isAddExerciseDialogOpen = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Exercise")
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }

        // Add Exercise Dialog / Picker
        if (isAddExerciseDialogOpen) {
            AlertDialog(
                onDismissRequest = { isAddExerciseDialogOpen = false },
                title = { Text("Select Exercise") },
                text = {
                    Box(modifier = Modifier.height(400.dp)) {
                        ExerciseLibraryScreen(
                            exerciseViewModel = exerciseViewModel,
                            onSelectExercise = { exercise ->
                                exerciseToConfigure = exercise
                                plannedSetsText = "3"
                                minimumRepsText = "8"
                                maximumRepsText = "12"
                                isAddExerciseDialogOpen = false
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { isAddExerciseDialogOpen = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        exerciseToConfigure?.let { exercise ->
            val plannedSets = plannedSetsText.toIntOrNull()
            val minReps = minimumRepsText.toIntOrNull()
            val maxReps = maximumRepsText.toIntOrNull()
            val rangeIsValid = (minimumRepsText.isBlank() && maximumRepsText.isBlank()) ||
                (minReps != null && maxReps != null && minReps > 0 && minReps <= maxReps)
            AlertDialog(
                onDismissRequest = { exerciseToConfigure = null },
                title = { Text("Configure ${exercise.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = plannedSetsText,
                            onValueChange = { plannedSetsText = it.filter(Char::isDigit) },
                            label = { Text("Planned working sets") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minimumRepsText,
                            onValueChange = { minimumRepsText = it.filter(Char::isDigit) },
                            label = { Text("Target minimum reps (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = maximumRepsText,
                            onValueChange = { maximumRepsText = it.filter(Char::isDigit) },
                            label = { Text("Target maximum reps (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        if (!rangeIsValid) {
                            Text("Enter both rep targets, or leave both blank. Minimum must not exceed maximum.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = (plannedSets ?: 0) > 0 && rangeIsValid,
                        onClick = {
                            activeSession?.session?.id?.let { sessionId ->
                                activeWorkoutViewModel.addExerciseToWorkout(
                                    sessionId = sessionId,
                                    exercise = exercise,
                                    minReps = minReps,
                                    maxReps = maxReps,
                                    plannedSets = plannedSets ?: 3
                                )
                            }
                            exerciseToConfigure = null
                        }
                    ) { Text("Add exercise") }
                },
                dismissButton = { TextButton(onClick = { exerciseToConfigure = null }) { Text("Cancel") } }
            )
        }

        // Finish Workout Confirmation Dialog
        if (isFinishDialogOpen) {
            AlertDialog(
                onDismissRequest = { isFinishDialogOpen = false },
                title = { Text("Finish Workout") },
                text = {
                    Column {
                        Text("Great job completing your workout session! Enter any overall workout notes below:")
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = workoutComment,
                            onValueChange = { workoutComment = it },
                            label = { Text("Workout Comment (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            activeSession?.session?.id?.let { sessionId ->
                                activeWorkoutViewModel.finishWorkout(sessionId, workoutComment.trim().takeIf { it.isNotBlank() })
                            }
                            isFinishDialogOpen = false
                            onNavigateBack()
                        }
                    ) {
                        Text("Save & Finish")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isFinishDialogOpen = false }) {
                        Text("Keep Editing")
                    }
                }
            )
        }
    }
}

private fun formatElapsedTime(totalSeconds: Long): String {
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

@Composable
fun ExerciseWorkoutCard(
    exerciseWithSets: WorkoutExerciseWithSets,
    weightUnit: WeightUnit,
    onUpdateSet: (WorkoutSet) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val we = exerciseWithSets.workoutExercise
    val targetRepText = if (we.targetMinReps != null && we.targetMaxReps != null) {
        "Target: ${we.targetMinReps}–${we.targetMaxReps} reps"
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(we.exerciseName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (targetRepText != null) {
                        Text(targetRepText, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    we.instructions?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move exercise up")
                    }
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move exercise down")
                    }
                    IconButton(onClick = onDeleteExercise, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete exercise", tint = Color.Gray, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Set Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Set", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                Text("Type", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(72.dp))
                Text("Weight (${weightUnit.symbol})", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Reps", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            exerciseWithSets.sets.sortedBy { it.setOrder }.forEachIndexed { idx, set ->
                SetRow(
                    setNumber = idx + 1,
                    workoutSet = set,
                    weightUnit = weightUnit,
                    minReps = we.targetMinReps,
                    maxReps = we.targetMaxReps,
                    onUpdateSet = onUpdateSet,
                    onDeleteSet = { onDeleteSet(set.id) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onAddSet,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Set", fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun SetRow(
    setNumber: Int,
    workoutSet: WorkoutSet,
    weightUnit: WeightUnit,
    minReps: Int?,
    maxReps: Int?,
    onUpdateSet: (WorkoutSet) -> Unit,
    onDeleteSet: () -> Unit
) {
    var weightText by remember(workoutSet.weightKg, weightUnit) {
        mutableStateOf(if (workoutSet.weightKg > 0) weightUnit.convertFromKg(workoutSet.weightKg).toString() else "")
    }
    var repsText by remember(workoutSet.actualReps) {
        mutableStateOf(if (workoutSet.actualReps > 0) workoutSet.actualReps.toString() else "")
    }
    var showCommentDialog by remember(workoutSet.id) { mutableStateOf(false) }
    var commentDraft by remember(workoutSet.id, workoutSet.comment) {
        mutableStateOf(workoutSet.comment.orEmpty())
    }
    var showTypeMenu by remember { mutableStateOf(false) }

    val feedback = RepFeedback.calculate(workoutSet.actualReps, minReps, maxReps)

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Set Number
            Row(modifier = Modifier.width(36.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(setNumber.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            // Set Type Selector
            Box(modifier = Modifier.width(72.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clickable { showTypeMenu = true }
                ) {
                    Text(
                        text = workoutSet.setType.displayName.take(4),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }

                DropdownMenu(
                    expanded = showTypeMenu,
                    onDismissRequest = { showTypeMenu = false }
                ) {
                    SetType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.displayName) },
                            onClick = {
                                showTypeMenu = false
                                onUpdateSet(workoutSet.copy(setType = type))
                            }
                        )
                    }
                }
            }

            // Weight Input
            OutlinedTextField(
                value = weightText,
                onValueChange = { input ->
                    weightText = input
                    val displayWeight = input.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onUpdateSet(workoutSet.copy(weightKg = weightUnit.convertToKg(displayWeight)))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            )

            // Reps Input
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { input ->
                        repsText = input
                        val reps = input.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        onUpdateSet(workoutSet.copy(actualReps = reps))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                if (workoutSet.isPR) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Personal record: ${workoutSet.prType ?: "new record"}",
                        tint = Color(0xFFFF5722),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Completed Checkbox
            Checkbox(
                checked = workoutSet.isCompleted,
                onCheckedChange = { checked ->
                    val displayWeight = weightText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: weightUnit.convertFromKg(workoutSet.weightKg)
                    val weight = weightUnit.convertToKg(displayWeight)
                    val reps = repsText.toIntOrNull()?.coerceAtLeast(0) ?: workoutSet.actualReps
                    onUpdateSet(workoutSet.copy(isCompleted = checked, weightKg = weight, actualReps = reps))
                },
                modifier = Modifier.width(44.dp)
            )
        }

        // Rep Range Feedback Badge
        if (workoutSet.actualReps > 0 && feedback != RepFeedback.NO_TARGET) {
            Row(
                modifier = Modifier.padding(start = 36.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepFeedbackChip(feedback = feedback)
            }
        }
        TextButton(
            onClick = { showCommentDialog = true },
            modifier = Modifier.padding(start = 32.dp)
        ) {
            Text(if (workoutSet.comment.isNullOrBlank()) "Add set note" else "Edit set note", fontSize = 12.sp)
        }
        if (showCommentDialog) {
            AlertDialog(
                onDismissRequest = { showCommentDialog = false },
                title = { Text("Set comment") },
                text = {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        label = { Text("Comment") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdateSet(workoutSet.copy(comment = commentDraft.trim().takeIf { it.isNotEmpty() }))
                        showCommentDialog = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showCommentDialog = false }) { Text("Cancel") } }
            )
        }
    }
}

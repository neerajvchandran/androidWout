package com.example.woutx.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.model.SetType
import com.example.woutx.ui.components.PRFireBadge
import com.example.woutx.ui.viewmodel.HistoryViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.util.WeightUnit
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel
) {
    val completedSessions by historyViewModel.completedSessions.collectAsState()
    val selectedDate by historyViewModel.selectedDate.collectAsState()
    val unit by settingsViewModel.unit.collectAsState()

    var currentYearMonth by remember { mutableStateOf(YearMonth.now()) }
    var sessionToDelete by remember { mutableStateOf<WorkoutSession?>(null) }

    val workoutDates = remember(completedSessions) {
        completedSessions.map { session ->
            Instant.ofEpochMilli(session.session.startTime)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        }.toSet()
    }

    val filteredSessions = remember(completedSessions, selectedDate) {
        completedSessions.filter { session ->
            val sessionDate = Instant.ofEpochMilli(session.session.startTime)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            sessionDate == selectedDate
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workout History", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Calendar Header Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentYearMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentYearMonth.year}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Row {
                    TextButton(onClick = {
                        currentYearMonth = YearMonth.now()
                        historyViewModel.selectDate(LocalDate.now())
                    }) { Text("Today") }
                    IconButton(onClick = { currentYearMonth = currentYearMonth.minusMonths(1) }) {
                        Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Prev Month")
                    }
                    IconButton(onClick = { currentYearMonth = currentYearMonth.plusMonths(1) }) {
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next Month")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Grid
            CalendarGrid(
                yearMonth = currentYearMonth,
                selectedDate = selectedDate,
                workoutDates = workoutDates,
                onDateSelected = { historyViewModel.selectDate(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Workouts on ${selectedDate.month.name.take(3)} ${selectedDate.dayOfMonth}, ${selectedDate.year}",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No workouts recorded on this date.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredSessions) { session ->
                        CompletedWorkoutCard(
                            sessionWithSets = session,
                            weightUnit = unit,
                            onDelete = { sessionToDelete = session.session },
                            onUpdateComment = { historyViewModel.updateSessionComment(session.session.id, it) },
                            onUpdateSet = historyViewModel::updateWorkoutSet
                        )
                    }
                }
            }
        }

        if (sessionToDelete != null) {
            AlertDialog(
                onDismissRequest = { sessionToDelete = null },
                title = { Text("Delete Workout?") },
                text = { Text("Are you sure you want to delete this completed workout? This action cannot be undone.") },
                confirmButton = {
                    Button(
                        onClick = {
                            sessionToDelete?.let { historyViewModel.deleteSession(it) }
                            sessionToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { sessionToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun CalendarGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    workoutDates: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit
) {
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value % 7

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(day, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.height(200.dp)
        ) {
            items(firstDayOfWeek) {
                Box(modifier = Modifier.size(36.dp))
            }
            items(daysInMonth) { dayIndex ->
                val date = yearMonth.atDay(dayIndex + 1)
                val isSelected = date == selectedDate
                val hasWorkout = workoutDates.contains(date)

                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(36.dp)
                        .background(
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            },
                            shape = CircleShape
                        )
                        .clickable { onDateSelected(date) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = (dayIndex + 1).toString(),
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (hasWorkout) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(
                                        color = if (isSelected) Color.White else Color(0xFFFF5722),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompletedWorkoutCard(
    sessionWithSets: SessionWithExercisesAndSets,
    weightUnit: WeightUnit,
    onDelete: () -> Unit,
    onUpdateComment: (String) -> Unit,
    onUpdateSet: (WorkoutSet, Long) -> Unit
) {
    val dateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val timeStr = dateFormat.format(Date(sessionWithSets.session.startTime))
    val durationSeconds = sessionWithSets.session.endTime?.let { ((it - sessionWithSets.session.startTime) / 1_000).coerceAtLeast(0) }
    var editingSet by remember { mutableStateOf<WorkoutSet?>(null) }
    var editingExerciseId by remember { mutableStateOf<Long?>(null) }
    var setWeightDraft by remember { mutableStateOf("") }
    var setRepsDraft by remember { mutableStateOf("") }
    var setCommentDraft by remember { mutableStateOf("") }
    var setTypeMenuExpanded by remember { mutableStateOf(false) }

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
                    Text(sessionWithSets.session.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = "Started at $timeStr${durationSeconds?.let { " · ${it / 60} min" }.orEmpty()}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
                }
            }

            if (!sessionWithSets.session.workoutComment.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notes: ${sessionWithSets.session.workoutComment}",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            sessionWithSets.exercises.forEach { ex ->
                Text(ex.workoutExercise.exerciseName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                ex.sets.sortedBy { it.setOrder }.forEach { set ->
                    Column(modifier = Modifier.padding(start = 8.dp, top = 2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Set ${set.setOrder}: ${weightUnit.format(set.weightKg)} × ${set.actualReps} reps · ${set.setType.displayName}" +
                                    if (set.isCompleted) "" else " · Not completed",
                                fontSize = 13.sp
                            )
                            if (set.isCompleted && set.isPR) {
                                Spacer(modifier = Modifier.width(6.dp))
                                PRFireBadge()
                            }
                            IconButton(
                                onClick = {
                                    editingSet = set
                                    editingExerciseId = ex.workoutExercise.exerciseId
                                    setWeightDraft = weightUnit.convertFromKg(set.weightKg).toString()
                                    setRepsDraft = set.actualReps.toString()
                                    setCommentDraft = set.comment.orEmpty()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit set ${set.setOrder}", modifier = Modifier.size(16.dp))
                            }
                        }
                        set.comment?.takeIf { it.isNotBlank() }?.let {
                            Text("Set note: $it", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    var isEditingComment by remember(sessionWithSets.session.id) { mutableStateOf(false) }
    var commentDraft by remember(sessionWithSets.session.id, sessionWithSets.session.workoutComment) {
        mutableStateOf(sessionWithSets.session.workoutComment.orEmpty())
    }
    TextButton(onClick = { isEditingComment = true }) {
        Text(if (sessionWithSets.session.workoutComment.isNullOrBlank()) "Add workout comment" else "Edit workout comment")
    }
    if (isEditingComment) {
        AlertDialog(
            onDismissRequest = { isEditingComment = false },
            title = { Text("Workout comment") },
            text = {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    label = { Text("Comment") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateComment(commentDraft.trim())
                    isEditingComment = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { isEditingComment = false }) { Text("Cancel") } }
        )
    }
    editingSet?.let { set ->
        AlertDialog(
            onDismissRequest = { editingSet = null },
            title = { Text("Edit set ${set.setOrder}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setWeightDraft,
                        onValueChange = { setWeightDraft = it },
                        label = { Text("Weight (${weightUnit.symbol})") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = setRepsDraft,
                        onValueChange = { setRepsDraft = it.filter(Char::isDigit) },
                        label = { Text("Actual reps") },
                        singleLine = true
                    )
                    Box {
                        TextButton(onClick = { setTypeMenuExpanded = true }) { Text("Set type: ${set.setType.displayName}") }
                        DropdownMenu(
                            expanded = setTypeMenuExpanded,
                            onDismissRequest = { setTypeMenuExpanded = false }
                        ) {
                            SetType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.displayName) },
                                    onClick = {
                                        editingSet = set.copy(setType = type)
                                        setTypeMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = setCommentDraft,
                        onValueChange = { setCommentDraft = it },
                        label = { Text("Set comment (optional)") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = set.copy(
                        weightKg = weightUnit.convertToKg(
                            setWeightDraft.toDoubleOrNull()?.coerceAtLeast(0.0) ?: weightUnit.convertFromKg(set.weightKg)
                        ),
                        actualReps = setRepsDraft.toIntOrNull()?.coerceAtLeast(0) ?: set.actualReps,
                        comment = setCommentDraft.trim().takeIf { it.isNotEmpty() }
                    )
                    editingExerciseId?.let { onUpdateSet(updated, it) }
                    editingSet = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingSet = null }) { Text("Cancel") } }
        )
    }
}

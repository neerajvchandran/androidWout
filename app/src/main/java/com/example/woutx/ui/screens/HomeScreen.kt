package com.example.woutx.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.TemplateWithExercises
import com.example.woutx.ui.components.PRFireBadge
import com.example.woutx.ui.viewmodel.ActiveWorkoutViewModel
import com.example.woutx.ui.viewmodel.HistoryViewModel
import com.example.woutx.ui.viewmodel.ProgressViewModel
import com.example.woutx.data.viewmodel.TemplateViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.util.WeightUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activeWorkoutViewModel: ActiveWorkoutViewModel,
    templateViewModel: TemplateViewModel,
    historyViewModel: HistoryViewModel,
    progressViewModel: ProgressViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToActiveWorkout: () -> Unit,
    onNavigateToRoutines: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val activeSession by activeWorkoutViewModel.activeSession.collectAsState()
    val templates by templateViewModel.templates.collectAsState()
    val completedSessions by historyViewModel.completedSessions.collectAsState()
    val prs by progressViewModel.allPRs.collectAsState()
    val unit by settingsViewModel.unit.collectAsState()
    val weekStart = remember { LocalDate.now().with(DayOfWeek.MONDAY) }
    val weeklyWorkoutCount = remember(completedSessions, weekStart) {
        completedSessions.count { item ->
            Instant.ofEpochMilli(item.session.startTime).atZone(ZoneId.systemDefault()).toLocalDate() >= weekStart
        }
    }
    val recentExerciseNames = remember(completedSessions) {
        completedSessions.flatMap { session ->
            session.exercises.sortedByDescending { it.workoutExercise.orderIndex }.map { it.workoutExercise.exerciseName }
        }.distinct().take(5)
    }

    val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("wOutX", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active Workout Banner (If In Progress)
            if (activeSession != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToActiveWorkout() },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "WORKOUT IN PROGRESS",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeSession?.session?.name ?: "Active Workout",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Button(
                                onClick = onNavigateToActiveWorkout,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Resume")
                            }
                        }
                    }
                }
            }

            // Quick Actions: Start Workout
            item {
                Text("Start Workout", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            activeWorkoutViewModel.startCustomWorkout()
                            onNavigateToActiveWorkout()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom Workout")
                    }
                    OutlinedButton(
                        onClick = onNavigateToRoutines,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("From Routine")
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("$weeklyWorkoutCount workouts this week", fontWeight = FontWeight.Bold)
                        if (recentExerciseNames.isNotEmpty()) {
                            Text("Recently trained: ${recentExerciseNames.joinToString(", ")}", fontSize = 13.sp)
                        }
                    }
                }
            }

            // Routines / Templates
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Routines", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        text = "See all",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onNavigateToRoutines() }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (templates.isEmpty()) {
                    Text("No saved routines yet. Create one under Routines!", color = Color.Gray, fontSize = 14.sp)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(templates) { template ->
                            RoutineQuickCard(
                                template = template,
                                onStart = {
                                    activeWorkoutViewModel.startWorkoutFromTemplate(template.template.id)
                                    onNavigateToActiveWorkout()
                                }
                            )
                        }
                    }
                }
            }

            // Personal Records (PRs 🔥)
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "PR Fire",
                        tint = Color(0xFFFF5722)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recent Personal Records 🔥", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (prs.isEmpty()) {
                    Text("No personal records logged yet. Complete sets to earn PR badges!", color = Color.Gray, fontSize = 14.sp)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(prs) { pr ->
                            Card(
                                modifier = Modifier.width(200.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("PR Record", fontSize = 12.sp, color = Color.Gray)
                                        PRFireBadge()
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = unit.format(pr.maxWeightKg),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Max Weight (${pr.maxRepsAtMaxWeight} reps)",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Workouts
            item {
                Text("Recent Activity", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))

                if (completedSessions.isEmpty()) {
                    Text("No completed workouts yet. Start logging your first workout!", color = Color.Gray, fontSize = 14.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        completedSessions.take(3).forEach { session ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(session.session.name, fontWeight = FontWeight.Bold)
                                        Text(dateFormat.format(Date(session.session.startTime)), fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${session.exercises.size} exercises logged",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoutineQuickCard(
    template: TemplateWithExercises,
    onStart: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(220.dp)
            .clickable { onStart() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(template.template.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${template.templateExercises.size} exercises",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Start", fontSize = 13.sp)
            }
        }
    }
}

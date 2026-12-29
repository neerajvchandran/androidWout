package com.example.woutx.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.SessionWithExercisesAndSets
import com.example.woutx.data.model.SetType
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.ui.components.PRFireBadge
import com.example.woutx.ui.viewmodel.ExerciseViewModel
import com.example.woutx.ui.viewmodel.ProgressViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.util.WeightUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProgressMetric(val label: String) {
    WEIGHT("Weight"),
    REPS("Reps")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    progressViewModel: ProgressViewModel,
    exerciseViewModel: ExerciseViewModel,
    settingsViewModel: SettingsViewModel
) {
    val prs by progressViewModel.allPRs.collectAsState()
    val exercises by exerciseViewModel.exercises.collectAsState()
    val selectedExerciseId by progressViewModel.selectedExerciseId.collectAsState()
    val exerciseHistory by progressViewModel.exerciseHistory.collectAsState()
    val unit by settingsViewModel.unit.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var metric by remember { mutableStateOf(ProgressMetric.WEIGHT) }
    val selectedExercise = exercises.firstOrNull { it.id == selectedExerciseId }
    val occurrences = remember(exerciseHistory, selectedExerciseId) {
        exerciseHistory.mapNotNull { session ->
            val exercise = session.exercises.firstOrNull { it.workoutExercise.exerciseId == selectedExerciseId }
                ?: return@mapNotNull null
            val workingSets = exercise.sets.filter { it.isCompleted && it.setType.isWorking }
            if (workingSets.isEmpty()) null else session to workingSets
        }.sortedBy { it.first.session.startTime }
    }
    val chartPoints = remember(occurrences, metric, unit) {
        occurrences.mapNotNull { (session, sets) ->
            val value = when (metric) {
                ProgressMetric.WEIGHT -> sets.maxOfOrNull { unit.convertFromKg(it.weightKg) } ?: 0.0
                ProgressMetric.REPS -> sets.maxOfOrNull { it.actualReps }?.toDouble() ?: 0.0
            }
            if (value <= 0.0) null else session.session.startTime to value
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Progress & Personal Records", fontWeight = FontWeight.Bold) }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Personal Records", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }

            if (prs.isEmpty()) {
                item { Text("No personal records yet. Complete a working set to establish a record.") }
            } else {
                items(prs, key = { "pr-${it.exerciseId}" }) { pr ->
                    val exerciseName = exercises.firstOrNull { it.id == pr.exerciseId }?.name ?: "Exercise ${pr.exerciseId}"
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(exerciseName, fontWeight = FontWeight.Bold)
                                PRFireBadge()
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Max weight: ${unit.format(pr.maxWeightKg)}")
                                Text("Max reps: ${pr.maxReps}")
                                Text("Est. 1RM: ${unit.format(pr.maxEstimated1RM)}")
                            }
                            Text("Max volume: ${unit.format(pr.maxVolumeKg)} × reps", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("Exercise progression", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = menuExpanded, onExpandedChange = { menuExpanded = it }) {
                    OutlinedTextField(
                        value = selectedExercise?.name.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Choose an exercise") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        exercises.forEach { exercise ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(exercise.name) },
                                onClick = {
                                    progressViewModel.selectExercise(exercise.id)
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedExerciseId != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressMetric.entries.forEach { option ->
                            FilterChip(
                                selected = metric == option,
                                onClick = { metric = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = when (metric) {
                            ProgressMetric.WEIGHT -> "Chart rule: heaviest completed working set per workout (${unit.symbol})."
                            ProgressMetric.REPS -> "Chart rule: highest reps in a completed working set per workout."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (chartPoints.isEmpty()) {
                        Text("No completed working sets to chart yet.", modifier = Modifier.padding(vertical = 12.dp))
                    } else {
                        ProgressChart(chartPoints, MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatDate(chartPoints.first().first), style = MaterialTheme.typography.labelSmall)
                            Text(formatDate(chartPoints.last().first), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                item { Text("Recorded sessions", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                if (occurrences.isEmpty()) {
                    item { Text("No recorded sessions for this exercise yet.") }
                } else {
                    items(occurrences, key = { "session-${it.first.session.id}" }) { (session, sets) ->
                        val exerciseName = selectedExercise?.name ?: "Exercise"
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${formatDate(session.session.startTime)} · ${session.session.name}", fontWeight = FontWeight.Bold)
                                Text(exerciseName, style = MaterialTheme.typography.bodySmall)
                                sets.sortedBy { it.setOrder }.forEach { set ->
                                    Text(formatSet(set, unit), style = MaterialTheme.typography.bodyMedium)
                                    set.comment?.takeIf { it.isNotBlank() }?.let {
                                        Text("Set note: $it", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                session.session.workoutComment?.takeIf { it.isNotBlank() }?.let {
                                    Text("Workout note: $it", style = MaterialTheme.typography.bodySmall)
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
private fun ProgressChart(points: List<Pair<Long, Double>>, color: androidx.compose.ui.graphics.Color) {
    val minValue = points.minOf { it.second }
    val maxValue = points.maxOf { it.second }
    val spread = (maxValue - minValue).takeIf { it > 0.0 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(180.dp).padding(vertical = 12.dp)) {
        val left = 12.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 12.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        drawLine(color.copy(alpha = 0.35f), Offset(left, bottom), Offset(right, bottom), strokeWidth = 1.dp.toPx())
        val path = Path()
        points.forEachIndexed { index, point ->
            val x = if (points.size == 1) (left + right) / 2f else left + (right - left) * index / (points.size - 1)
            val y = bottom - ((point.second - minValue) / spread).toFloat() * (bottom - top)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        if (points.size > 1) drawPath(path, color, style = Stroke(width = 2.dp.toPx()))
    }
}

private fun formatSet(set: WorkoutSet, unit: WeightUnit): String =
    "Set ${set.setOrder} · ${set.setType.displayName} · ${unit.format(set.weightKg)} × ${set.actualReps} reps"

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))

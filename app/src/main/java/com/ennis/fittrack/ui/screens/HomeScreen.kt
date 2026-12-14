package com.ennis.fittrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import com.ennis.fittrack.data.WeightUnit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.Format
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: WorkoutViewModel,
    onAddWorkout: () -> Unit,
    onOpenWorkout: (Long) -> Unit
) {
    val workouts by vm.workouts.collectAsState()

    val goal by vm.weeklyGoal.collectAsState()
    var editingGoal by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // "This week" = since the start of the calendar week, so it lines up with the weekly goal
    val weekStart = WorkoutViewModel.startOfWeek().timeInMillis
    val thisWeek = workouts.filter { it.date >= weekStart }
    val streak = WorkoutViewModel.weekStreak(workouts, goal)
    val totalVolume = workouts.sumOf { it.volume }
    val weekMinutes = thisWeek.sumOf { it.durationMin }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FitTrack", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddWorkout,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Log Workout") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("$greeting 👋", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (thisWeek.isEmpty()) "No workouts this week yet. Let's get one in!"
                    else "You've trained ${thisWeek.size} time${if (thisWeek.size == 1) "" else "s"} this week. Keep it up!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                WeeklyGoalCard(done = thisWeek.size, goal = goal, streak = streak, onEditGoal = { editingGoal = true })
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Workouts this week", thisWeek.size.toString(), Modifier.weight(1f))
                    StatCard("Minutes this week", weekMinutes.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        "Total workouts", workouts.size.toString(), Modifier.weight(1f),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StatCard(
                        "Total ${Format.unitLabel} lifted", Format.volume(totalVolume), Modifier.weight(1f),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (workouts.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🏋️", style = MaterialTheme.typography.displaySmall)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "No workouts logged yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Tap “Log Workout” to record your first session, or load some sample data to explore the app.",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onAddWorkout) { Text("Log your first workout") }
                            OutlinedButton(onClick = { vm.loadSampleData() }) { Text("Load sample data") }
                        }
                    }
                }
            } else {
                item {
                    Text("Recent workouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(workouts.take(3), key = { it.id }) { w ->
                    WorkoutCard(w) { onOpenWorkout(w.id) }
                }
                item { Spacer(Modifier.height(72.dp)) } // room for the floating button
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Settings") },
            text = {
                Column {
                    Text("Weight unit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        WeightUnit.entries.forEachIndexed { i, u ->
                            SegmentedButton(
                                selected = Format.unit == u,
                                onClick = { Format.unit = u; vm.saveUnit(u) },
                                shape = SegmentedButtonDefaults.itemShape(i, WeightUnit.entries.size),
                                label = { Text(if (u == WeightUnit.LBS) "Pounds (lbs)" else "Kilograms (kg)") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Switching converts everything you've logged — nothing is lost.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } }
        )
    }

    if (editingGoal) {
        var draft by remember { mutableStateOf(goal) }
        AlertDialog(
            onDismissRequest = { editingGoal = false },
            title = { Text("Weekly goal") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { if (draft > 1) draft-- }) { Text("−", fontSize = 20.sp) }
                    Text(
                        "$draft workout${if (draft == 1) "" else "s"} / week",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(onClick = { if (draft < 14) draft++ }) { Text("+", fontSize = 20.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setWeeklyGoal(draft); editingGoal = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingGoal = false }) { Text("Cancel") }
            }
        )
    }
}

/** Progress toward this week's workout goal, plus the current streak. */
@Composable
private fun WeeklyGoalCard(done: Int, goal: Int, streak: Int, onEditGoal: () -> Unit) {
    Card(onClick = onEditGoal, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Weekly goal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("Edit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                "$done of $goal workouts",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            LinearProgressIndicator(
                progress = { (done.toFloat() / goal).coerceAtMost(1f) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    if (done >= goal) "Goal reached this week 🎉"
                    else "${goal - done} more to hit your goal",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                if (streak > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "🔥 $streak-week streak",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

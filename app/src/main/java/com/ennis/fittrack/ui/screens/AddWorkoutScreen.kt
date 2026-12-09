package com.ennis.fittrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ennis.fittrack.data.Exercise
import com.ennis.fittrack.data.ExerciseSet
import com.ennis.fittrack.data.Workout

/** Editable form state — text fields hold Strings until the user taps Save. */
private class EditSet(reps: String = "", weight: String = "") {
    var reps by mutableStateOf(reps)
    var weight by mutableStateOf(weight)
}

private class EditExercise(name: String = "") {
    var name by mutableStateOf(name)
    val sets: SnapshotStateList<EditSet> = mutableStateListOf(EditSet())
}

private val workoutTemplates = listOf("Push Day", "Pull Day", "Leg Day", "Full Body", "Cardio")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkoutScreen(
    onSave: (Workout) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val exercises = remember { mutableStateListOf(EditExercise()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun trySave() {
        if (name.isBlank()) {
            error = "Give your workout a name."
            return
        }
        val built = exercises
            .filter { it.name.isNotBlank() }
            .map { ex ->
                Exercise(
                    name = ex.name.trim(),
                    sets = ex.sets.mapNotNull { s ->
                        val reps = s.reps.toIntOrNull()
                        val weight = s.weight.ifBlank { "0" }.toDoubleOrNull()
                        if (reps != null && reps > 0 && weight != null && weight >= 0) ExerciseSet(reps, weight) else null
                    }
                )
            }
            .filter { it.sets.isNotEmpty() }

        if (built.isEmpty()) {
            error = "Add at least one exercise with reps filled in."
            return
        }
        onSave(
            Workout(
                id = System.currentTimeMillis(),
                name = name.trim(),
                date = System.currentTimeMillis(),
                durationMin = duration.toIntOrNull() ?: 0,
                notes = notes.trim(),
                exercises = built
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log Workout", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = { TextButton(onClick = { trySave() }) { Text("SAVE") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Workout name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            // Quick-pick templates
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                workoutTemplates.forEach { t ->
                    FilterChip(
                        selected = name == t,
                        onClick = { name = t; error = null },
                        label = { Text(t) }
                    )
                }
            }
            OutlinedTextField(
                value = duration,
                onValueChange = { v -> duration = v.filter { it.isDigit() } },
                label = { Text("Duration (minutes)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Exercises", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            exercises.forEachIndexed { index, ex ->
                ExerciseEditor(
                    number = index + 1,
                    exercise = ex,
                    canRemove = exercises.size > 1,
                    onRemove = { exercises.remove(ex) },
                    onChange = { error = null }
                )
            }

            OutlinedButton(
                onClick = { exercises.add(EditExercise()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add exercise")
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(onClick = { trySave() }, modifier = Modifier.fillMaxWidth()) {
                Text("Save Workout")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ExerciseEditor(
    number: Int,
    exercise: EditExercise,
    canRemove: Boolean,
    onRemove: () -> Unit,
    onChange: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = exercise.name,
                    onValueChange = { exercise.name = it; onChange() },
                    label = { Text("Exercise $number (e.g. Bench Press)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove exercise")
                    }
                }
            }

            exercise.sets.forEachIndexed { i, set ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Set ${i + 1}", modifier = Modifier.width(44.dp), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = set.reps,
                        onValueChange = { v -> set.reps = v.filter { it.isDigit() }.take(3); onChange() },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = set.weight,
                        onValueChange = { v ->
                            set.weight = v.filter { it.isDigit() || it == '.' }.take(6); onChange()
                        },
                        label = { Text("Lbs") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    if (exercise.sets.size > 1) {
                        IconButton(onClick = { exercise.sets.remove(set) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove set")
                        }
                    }
                }
            }

            TextButton(onClick = {
                // Copy the last set's numbers to make logging faster
                val last = exercise.sets.lastOrNull()
                exercise.sets.add(EditSet(last?.reps ?: "", last?.weight ?: ""))
            }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add set")
            }
        }
    }
}

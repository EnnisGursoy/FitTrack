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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ennis.fittrack.data.Exercise
import com.ennis.fittrack.data.Routine
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.Format
import com.ennis.fittrack.data.ExerciseSet
import com.ennis.fittrack.data.Workout

/** Editable form state — text fields hold Strings until the user taps Save. */
private class EditSet(reps: String = "", weight: String = "") {
    var reps by mutableStateOf(reps)
    var weight by mutableStateOf(weight)
}

private class EditExercise(name: String = "", sets: List<EditSet> = listOf(EditSet())) {
    var name by mutableStateOf(name)
    val sets: SnapshotStateList<EditSet> = mutableStateListOf(*sets.toTypedArray())
}

private fun Exercise.toEdit() = EditExercise(
    name = name,
    sets = sets.map { EditSet(it.reps.toString(), Format.weightInput(it.weight)) }.ifEmpty { listOf(EditSet()) }
)

private val workoutTemplates = listOf("Push Day", "Pull Day", "Leg Day", "Full Body", "Cardio")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWorkoutScreen(
    vm: WorkoutViewModel,
    onSave: (Workout) -> Unit,
    onBack: () -> Unit,
    /** When set, the form edits this workout instead of logging a new one. */
    editWorkoutId: Long? = null,
    /** When set, the form starts as a copy of this workout ("Do again"). */
    copyWorkoutId: Long? = null
) {
    // Read once when the screen opens; the workout list is already loaded by then.
    val editing = remember { editWorkoutId?.let { id -> vm.workouts.value.find { it.id == id } } }
    val source = editing ?: remember { copyWorkoutId?.let { id -> vm.workouts.value.find { it.id == id } } }

    var name by remember { mutableStateOf(source?.name ?: "") }
    var duration by remember { mutableStateOf(editing?.durationMin?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }
    val exercises = remember {
        (source?.exercises?.map { it.toEdit() }?.ifEmpty { null } ?: listOf(EditExercise())).toMutableStateList()
    }
    val workouts by vm.workouts.collectAsState()

    // Everything the user can type, so we can tell whether anything changed since the screen opened
    fun formSnapshot(): List<String> =
        listOf(name, duration, notes) +
            exercises.flatMap { e -> listOf(e.name) + e.sets.flatMap { listOf(it.reps, it.weight) } }
    val initialForm = remember { formSnapshot() }
    val hasUnsavedChanges = formSnapshot() != initialForm
    var confirmLeave by remember { mutableStateOf(false) }

    fun tryLeave() {
        if (hasUnsavedChanges) confirmLeave = true else onBack()
    }
    // System back button / gesture
    BackHandler(enabled = hasUnsavedChanges) { confirmLeave = true }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val routines by vm.routines.collectAsState()
    var routineToDelete by remember { mutableStateOf<Routine?>(null) }
    val knownExercises = remember(workouts, routines) { WorkoutViewModel.exerciseNames(workouts, routines) }

    fun applyRoutine(r: Routine) {
        name = r.name
        exercises.clear()
        exercises.addAll(r.exercises.map { it.toEdit() }.ifEmpty { listOf(EditExercise()) })
        error = null
        info = "Loaded \"${r.name}\" — adjust weights if needed, then save."
    }

    fun buildExercises(): List<Exercise> = exercises
        .filter { it.name.isNotBlank() }
        .map { ex ->
            Exercise(
                name = ex.name.trim(),
                sets = ex.sets.mapNotNull { s ->
                    val reps = s.reps.toIntOrNull()
                    // The form is in the user's unit; storage is always lbs
                    val weight = s.weight.ifBlank { "0" }.toDoubleOrNull()?.let { Format.toLbs(it) }
                    if (reps != null && reps > 0 && weight != null && weight >= 0) ExerciseSet(reps, weight) else null
                }
            )
        }
        .filter { it.sets.isNotEmpty() }

    fun trySaveRoutine() {
        info = null
        if (name.isBlank()) {
            error = "Give the routine a name first."
            return
        }
        val built = buildExercises()
        if (built.isEmpty()) {
            error = "Add at least one exercise with reps filled in."
            return
        }
        val replacing = routines.any { it.name.equals(name.trim(), ignoreCase = true) }
        vm.saveRoutine(Routine(id = System.currentTimeMillis(), name = name.trim(), exercises = built))
        error = null
        info = if (replacing) "Updated routine \"${name.trim()}\"." else "Saved routine \"${name.trim()}\"."
    }

    fun trySave() {
        if (name.isBlank()) {
            error = "Give your workout a name."
            return
        }
        val built = buildExercises()
        if (built.isEmpty()) {
            error = "Add at least one exercise with reps filled in."
            return
        }
        onSave(
            Workout(
                // Editing keeps the original id and date so the workout stays in the same place in History
                id = editing?.id ?: System.currentTimeMillis(),
                name = name.trim(),
                date = editing?.date ?: System.currentTimeMillis(),
                durationMin = duration.toIntOrNull() ?: 0,
                notes = notes.trim(),
                exercises = built
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editing != null) "Edit Workout" else "Log Workout", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { tryLeave() }) {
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
            if (routines.isNotEmpty()) {
                Text("My routines", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    routines.forEach { r ->
                        InputChip(
                            selected = name.trim().equals(r.name, ignoreCase = true),
                            onClick = { applyRoutine(r) },
                            label = { Text(r.name) },
                            trailingIcon = {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Delete routine ${r.name}",
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { routineToDelete = r }
                                )
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null; info = null },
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
                    suggestions = knownExercises,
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
            info?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
            }

            Button(onClick = { trySave() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (editing != null) "Save Changes" else "Save Workout")
            }
            OutlinedButton(onClick = { trySaveRoutine() }, modifier = Modifier.fillMaxWidth()) {
                Text("Save as routine")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(if (editing != null) "Discard changes?" else "Discard this workout?") },
            text = { Text("You have unsaved changes. If you leave now, they'll be lost.") },
            confirmButton = {
                TextButton(onClick = { confirmLeave = false; onBack() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text("Keep editing") }
            }
        )
    }

    routineToDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text("Delete routine?") },
            text = { Text("\"${r.name}\" will be removed from your routines. Logged workouts are not affected.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteRoutine(r.id); routineToDelete = null }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { routineToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseEditor(
    number: Int,
    exercise: EditExercise,
    canRemove: Boolean,
    suggestions: List<String>,
    onRemove: () -> Unit,
    onChange: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    // Names from past workouts that contain what's been typed so far
    val matches = remember(exercise.name, suggestions) {
        val q = exercise.name.trim()
        if (q.isEmpty()) emptyList()
        else suggestions.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(5)
    }
    val showMenu = menuOpen && matches.isNotEmpty()

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExposedDropdownMenuBox(
                    expanded = showMenu,
                    onExpandedChange = { menuOpen = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = exercise.name,
                        onValueChange = { exercise.name = it; menuOpen = true; onChange() },
                        label = { Text("Exercise $number (e.g. Bench Press)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(expanded = showMenu, onDismissRequest = { menuOpen = false }) {
                        matches.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = { exercise.name = m; menuOpen = false; onChange() },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                            )
                        }
                    }
                }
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
                        label = { Text(Format.unitLabel.replaceFirstChar { it.uppercase() }) },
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

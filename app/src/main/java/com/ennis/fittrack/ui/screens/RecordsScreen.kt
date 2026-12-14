package com.ennis.fittrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.Format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(vm: WorkoutViewModel, onOpenExercise: (String) -> Unit) {
    val workouts by vm.workouts.collectAsState()
    val records = WorkoutViewModel.personalRecords(workouts)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Personal Records", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        if (records.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Log some workouts and your best lifts will show up here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Est. 1RM uses the Epley formula: weight × (1 + reps ÷ 30). Tap an exercise to see your progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            itemsIndexed(records) { index, pr ->
                Card(onClick = { onOpenExercise(pr.exercise) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            when (index) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "💪" },
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(pr.exercise, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Best: ${Format.weight(pr.bestWeight)} ${Format.unitLabel} × ${pr.repsAtBest} · ${Format.date(pr.date)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                Format.whole(pr.estimatedOneRepMax),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("est. 1RM (${Format.unitLabel})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

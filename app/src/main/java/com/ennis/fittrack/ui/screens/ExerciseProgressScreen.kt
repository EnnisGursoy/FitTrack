package com.ennis.fittrack.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.ennis.fittrack.data.ExerciseSession
import com.ennis.fittrack.data.WeightUnit
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.Format
import kotlin.math.abs
import kotlin.math.roundToInt

/** Shows how one exercise's estimated 1RM has changed over time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseProgressScreen(
    vm: WorkoutViewModel,
    exercise: String,
    onBack: () -> Unit
) {
    val workouts by vm.workouts.collectAsState()
    val sessions = remember(workouts, exercise) { WorkoutViewModel.exerciseHistory(workouts, exercise) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(exercise, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (sessions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No sessions logged for this exercise yet.")
            }
            return@Scaffold
        }

        val first = sessions.first().estimatedOneRepMax
        val best = sessions.maxOf { it.estimatedOneRepMax }
        val change = sessions.last().estimatedOneRepMax - first

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Best est. 1RM", "${Format.whole(best)} ${Format.unitLabel}", Modifier.weight(1f))
                    StatCard(
                        "Change",
                        if (sessions.size < 2) "—"
                        else (if (change >= 0) "+" else "−") + "${Format.whole(abs(change))} ${Format.unitLabel}",
                        Modifier.weight(1f)
                    )
                    StatCard("Sessions", sessions.size.toString(), Modifier.weight(1f))
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Estimated 1RM over time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (sessions.size == 1) {
                            Text(
                                "Log this exercise again to see a trend line.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ProgressChart(sessions)
                    }
                }
            }
            item {
                Text("History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            // The table view of the same numbers, newest first
            items(sessions.reversed()) { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(Format.date(s.date), modifier = Modifier.weight(1f))
                    Text(
                        "${Format.weight(s.bestSet.weight)} × ${s.bestSet.reps} · ${s.totalSets} sets",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(Format.whole(s.estimatedOneRepMax), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
            }
        }
    }
}

/** Line chart of estimated 1RM per session. Tap a point to see its details. */
@Composable
private fun ProgressChart(sessions: List<ExerciseSession>) {
    var selected by remember(sessions) { mutableIntStateOf(sessions.lastIndex) }
    val sel = sessions[selected]

    val lineColor = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.merge(TextStyle(color = labelColor))

    // Readout for the tapped (or latest) session, above the plot
    Text(
        "${Format.date(sel.date)} · ${Format.whole(sel.estimatedOneRepMax)} ${Format.unitLabel} est. 1RM " +
            "(best set ${Format.weight(sel.bestSet.weight)} × ${sel.bestSet.reps})",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )

    // Plot in the display unit so the axis labels match what the user sees elsewhere
    val values = sessions.map { Format.convert(it.estimatedOneRepMax) }
    var lo = values.min()
    var hi = values.max()
    if (hi - lo < 10) { lo -= 5; hi += 5 }
    val pad = (hi - lo) * 0.1
    lo = (lo - pad).coerceAtLeast(0.0)
    hi += pad

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics {
                contentDescription = "Estimated one rep max went from ${values.first().roundToInt()} " +
                    "to ${values.last().roundToInt()} ${if (Format.unit == WeightUnit.KG) "kilograms" else "pounds"} over ${sessions.size} sessions"
            }
            .pointerInput(sessions) {
                detectTapGestures { tap ->
                    val left = 40.dp.toPx(); val right = size.width - 12.dp.toPx()
                    val step = if (sessions.size > 1) (right - left) / (sessions.size - 1) else 0f
                    selected = if (step == 0f) 0
                    else ((tap.x - left) / step).roundToInt().coerceIn(0, sessions.lastIndex)
                }
            }
    ) {
        val left = 40.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 22.dp.toPx()
        fun x(i: Int) = if (sessions.size == 1) (left + right) / 2 else left + (right - left) * i / (sessions.size - 1)
        fun y(v: Double) = (bottom - (bottom - top) * ((v - lo) / (hi - lo))).toFloat()

        // Recessive grid: three lines with value labels
        for (k in 0..2) {
            val v = lo + (hi - lo) * k / 2
            val gy = y(v)
            drawLine(gridColor, Offset(left, gy), Offset(right, gy), strokeWidth = 1.dp.toPx())
            val t = measurer.measure(v.roundToInt().toString(), labelStyle)
            drawText(t, topLeft = Offset(left - t.size.width - 6.dp.toPx(), gy - t.size.height / 2))
        }
        // First and last dates on the x axis
        val firstLabel = measurer.measure(Format.date(sessions.first().date), labelStyle)
        drawText(firstLabel, topLeft = Offset((x(0) - firstLabel.size.width / 2).coerceAtLeast(0f), bottom + 6.dp.toPx()))
        if (sessions.size > 1) {
            val lastLabel = measurer.measure(Format.date(sessions.last().date), labelStyle)
            drawText(lastLabel, topLeft = Offset((x(sessions.lastIndex) - lastLabel.size.width / 2).coerceAtMost(size.width - lastLabel.size.width), bottom + 6.dp.toPx()))
        }

        // Selected-point guide
        drawLine(gridColor, Offset(x(selected), top), Offset(x(selected), bottom), strokeWidth = 1.dp.toPx())

        // 2dp line
        if (sessions.size > 1) {
            val path = Path().apply {
                values.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) }
            }
            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // Markers with a surface ring; the selected one is larger
        values.forEachIndexed { i, v ->
            val r = if (i == selected) 6.dp.toPx() else 4.dp.toPx()
            drawCircle(surface, radius = r + 2.dp.toPx(), center = Offset(x(i), y(v)))
            drawCircle(lineColor, radius = r, center = Offset(x(i), y(v)))
        }
    }
}

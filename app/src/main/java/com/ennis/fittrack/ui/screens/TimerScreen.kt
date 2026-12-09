package com.ennis.fittrack.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val presets = listOf(30, 60, 90, 120, 180)

/** Rest timer between sets, with presets and a beep when time is up. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen() {
    var total by rememberSaveable { mutableIntStateOf(90) }
    var remaining by rememberSaveable { mutableIntStateOf(90) }
    var running by rememberSaveable { mutableStateOf(false) }
    var finished by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining--
        }
        if (running && remaining == 0) {
            finished = true
            try {
                val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 800)
                delay(900)
                tone.release()
            } catch (e: Exception) {
                // some emulators have no audio output
            }
            running = false
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Rest Timer", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (total == 0) 0f else remaining / total.toFloat() },
                    modifier = Modifier.size(240.dp),
                    strokeWidth = 12.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%d:%02d".format(remaining / 60, remaining % 60),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        when {
                            finished -> "Time's up! Next set 💪"
                            running -> "Resting…"
                            else -> "Ready"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { secs ->
                    FilterChip(
                        selected = total == secs,
                        onClick = {
                            total = secs
                            remaining = secs
                            running = false
                            finished = false
                        },
                        label = { Text(if (secs < 60) "${secs}s" else "${secs / 60}:${"%02d".format(secs % 60)}") }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (remaining == 0) remaining = total
                        finished = false
                        running = !running
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (running) "Pause" else "Start") }
                OutlinedButton(
                    onClick = {
                        running = false
                        finished = false
                        remaining = total
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Reset") }
            }
        }
    }
}

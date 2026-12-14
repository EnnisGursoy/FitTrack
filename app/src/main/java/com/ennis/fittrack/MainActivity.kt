package com.ennis.fittrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.FitTrackApp
import com.ennis.fittrack.ui.Format
import com.ennis.fittrack.ui.theme.FitTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Format.unit = WorkoutViewModel.savedUnit(this)
        setContent {
            FitTrackTheme {
                FitTrackApp()
            }
        }
    }
}

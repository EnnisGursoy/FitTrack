package com.ennis.fittrack.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import android.net.Uri
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ennis.fittrack.data.WorkoutViewModel
import com.ennis.fittrack.ui.screens.AddWorkoutScreen
import com.ennis.fittrack.ui.screens.ExerciseProgressScreen
import com.ennis.fittrack.ui.screens.HistoryScreen
import com.ennis.fittrack.ui.screens.HomeScreen
import com.ennis.fittrack.ui.screens.RecordsScreen
import com.ennis.fittrack.ui.screens.TimerScreen
import com.ennis.fittrack.ui.screens.WorkoutDetailScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("history", "History", Icons.Filled.DateRange),
    Tab("records", "Records", Icons.Filled.Star),
    Tab("timer", "Timer", Icons.Filled.Refresh)
)

@Composable
fun FitTrackApp(vm: WorkoutViewModel = viewModel()) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val openWorkout: (Long) -> Unit = { id -> nav.navigate("detail/$id") }
    val addWorkout: () -> Unit = { nav.navigate("add") }

    Scaffold(
        bottomBar = {
            // Only show the bottom bar on the four main tabs
            if (tabs.any { it.route == currentRoute }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(vm = vm, onAddWorkout = addWorkout, onOpenWorkout = openWorkout)
            }
            composable("history") {
                HistoryScreen(vm = vm, onAddWorkout = addWorkout, onOpenWorkout = openWorkout)
            }
            composable("records") {
                RecordsScreen(vm = vm, onOpenExercise = { name -> nav.navigate("progress/${Uri.encode(name)}") })
            }
            composable("timer") {
                TimerScreen()
            }
            // "add" alone logs a new workout; ?edit=<id> edits one, ?copy=<id> starts from a past one
            composable(
                route = "add?edit={edit}&copy={copy}",
                arguments = listOf(
                    navArgument("edit") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("copy") { type = NavType.LongType; defaultValue = -1L }
                )
            ) { entry ->
                val editId = entry.arguments?.getLong("edit")?.takeIf { it >= 0 }
                val copyId = entry.arguments?.getLong("copy")?.takeIf { it >= 0 }
                AddWorkoutScreen(
                    vm = vm,
                    editWorkoutId = editId,
                    copyWorkoutId = copyId,
                    onSave = { workout ->
                        if (editId != null) vm.updateWorkout(workout) else vm.addWorkout(workout)
                        nav.popBackStack()
                        // After "Do again", skip the old workout's page and land on the list showing the new one
                        if (copyId != null) nav.popBackStack()
                    },
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = "progress/{name}",
                arguments = listOf(navArgument("name") { type = NavType.StringType })
            ) { entry ->
                ExerciseProgressScreen(
                    vm = vm,
                    exercise = entry.arguments?.getString("name") ?: "",
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                WorkoutDetailScreen(
                    vm = vm,
                    workoutId = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { wid -> nav.navigate("add?edit=$wid") },
                    onRepeat = { wid -> nav.navigate("add?copy=$wid") }
                )
            }
        }
    }
}

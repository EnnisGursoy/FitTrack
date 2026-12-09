package com.ennis.fittrack.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the list of workouts for the whole app and saves every change to storage.
 * Screens observe [workouts] and redraw automatically when it changes.
 */
class WorkoutViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = WorkoutStorage(app)

    private val _workouts = MutableStateFlow<List<Workout>>(emptyList())
    val workouts: StateFlow<List<Workout>> = _workouts.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { storage.load() }
            _workouts.value = saved.sortedByDescending { it.date }
        }
    }

    fun addWorkout(workout: Workout) = update { listOf(workout) + it }

    fun deleteWorkout(id: Long) = update { list -> list.filterNot { it.id == id } }

    fun loadSampleData() = update { SampleData.workouts() + it }

    fun clearAll() = update { emptyList() }

    private fun update(change: (List<Workout>) -> List<Workout>) {
        val newList = change(_workouts.value).sortedByDescending { it.date }
        _workouts.value = newList
        viewModelScope.launch(Dispatchers.IO) { storage.save(newList) }
    }

    companion object {
        /** Finds the heaviest weight lifted for every exercise. */
        fun personalRecords(workouts: List<Workout>): List<PersonalRecord> {
            data class Entry(val name: String, val set: ExerciseSet, val date: Long)

            val entries = workouts.flatMap { w ->
                w.exercises.flatMap { ex -> ex.sets.map { Entry(ex.name.trim(), it, w.date) } }
            }
            return entries
                .groupBy { it.name.lowercase() }
                .map { (_, list) ->
                    val best = list.maxWith(compareBy<Entry> { it.set.weight }.thenBy { it.set.reps })
                    val best1rm = list.maxOf { epley(it.set) }
                    PersonalRecord(
                        exercise = best.name,
                        bestWeight = best.set.weight,
                        repsAtBest = best.set.reps,
                        estimatedOneRepMax = best1rm,
                        date = best.date
                    )
                }
                .sortedByDescending { it.estimatedOneRepMax }
        }

        /** Epley formula for estimated one-rep max. */
        private fun epley(s: ExerciseSet): Double =
            if (s.reps <= 1) s.weight else s.weight * (1 + s.reps / 30.0)
    }
}

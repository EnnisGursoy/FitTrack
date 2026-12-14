package com.ennis.fittrack.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Holds the list of workouts for the whole app and saves every change to storage.
 * Screens observe [workouts] and redraw automatically when it changes.
 */
class WorkoutViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = WorkoutStorage(app)

    private val _workouts = MutableStateFlow<List<Workout>>(emptyList())
    val workouts: StateFlow<List<Workout>> = _workouts.asStateFlow()

    private val routineStorage = RoutineStorage(app)

    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _weeklyGoal = MutableStateFlow(prefs.getInt("weeklyGoal", 3))
    /** How many workouts per week the user is aiming for. */
    val weeklyGoal: StateFlow<Int> = _weeklyGoal.asStateFlow()

    fun setWeeklyGoal(goal: Int) {
        val g = goal.coerceIn(1, 14)
        _weeklyGoal.value = g
        prefs.edit().putInt("weeklyGoal", g).apply()
    }

    /** Remembers the lbs/kg choice for next launch. Stored weights are always lbs. */
    fun saveUnit(unit: WeightUnit) {
        prefs.edit().putString("unit", unit.name).apply()
    }

    private val _routines = MutableStateFlow<List<Routine>>(emptyList())
    val routines: StateFlow<List<Routine>> = _routines.asStateFlow()

    // Changes wait for these, so a change made right at startup can't overwrite data that hasn't loaded yet
    private val workoutsLoaded = viewModelScope.launch {
        val saved = withContext(Dispatchers.IO) { storage.load() }
        _workouts.value = saved.sortedByDescending { it.date }
    }
    private val routinesLoaded = viewModelScope.launch {
        _routines.value = withContext(Dispatchers.IO) { routineStorage.load() }
    }

    /** One save at a time, and each save writes the newest list, so an older list can never be written last. */
    private val saveLock = Mutex()

    /** Saves a routine. A routine with the same name (ignoring case) is replaced. */
    fun saveRoutine(routine: Routine) = updateRoutines { list ->
        val i = list.indexOfFirst { it.name.equals(routine.name, ignoreCase = true) }
        if (i >= 0) list.toMutableList().also { it[i] = routine.copy(id = list[i].id) }
        else list + routine
    }

    fun deleteRoutine(id: Long) = updateRoutines { list -> list.filterNot { it.id == id } }

    private fun updateRoutines(change: (List<Routine>) -> List<Routine>) {
        viewModelScope.launch {
            routinesLoaded.join()
            _routines.value = change(_routines.value)
            withContext(Dispatchers.IO) { saveLock.withLock { routineStorage.save(_routines.value) } }
        }
    }

    fun addWorkout(workout: Workout) = update { listOf(workout) + it }

    /** Replaces the workout that has the same id (used when editing). */
    fun updateWorkout(workout: Workout) = update { list -> list.map { if (it.id == workout.id) workout else it } }

    fun deleteWorkout(id: Long) = update { list -> list.filterNot { it.id == id } }

    fun loadSampleData() = update { SampleData.workouts() + it }

    fun clearAll() = update { emptyList() }

    private fun update(change: (List<Workout>) -> List<Workout>) {
        viewModelScope.launch {
            workoutsLoaded.join()
            _workouts.value = change(_workouts.value).sortedByDescending { it.date }
            withContext(Dispatchers.IO) { saveLock.withLock { storage.save(_workouts.value) } }
        }
    }

    companion object {
        /** The unit the user picked last time (lbs if never set). */
        fun savedUnit(context: Context): WeightUnit =
            context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getString("unit", null)
                ?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() }
                ?: WeightUnit.LBS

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

        /**
         * Every exercise name the user has used, most-used first.
         * Keeps the spelling from the most recent use, so "bench press" and "Bench Press" appear once.
         */
        fun exerciseNames(workouts: List<Workout>, routines: List<Routine>): List<String> {
            val names = workouts.sortedByDescending { it.date }.flatMap { it.exercises } + routines.flatMap { it.exercises }
            return names
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
                .groupBy { it.lowercase() }
                .entries
                .sortedByDescending { it.value.size }
                .map { it.value.first() }
        }

        /** One point per workout that included [exercise], oldest first. */
        fun exerciseHistory(workouts: List<Workout>, exercise: String): List<ExerciseSession> =
            workouts.mapNotNull { w ->
                val sets = w.exercises.filter { it.name.trim().equals(exercise.trim(), ignoreCase = true) }.flatMap { it.sets }
                if (sets.isEmpty()) null
                else ExerciseSession(
                    date = w.date,
                    estimatedOneRepMax = sets.maxOf { epley(it) },
                    bestSet = sets.maxWith(compareBy<ExerciseSet> { it.weight }.thenBy { it.reps }),
                    totalSets = sets.size
                )
            }.sortedBy { it.date }

        /** Start of the current week (midnight on the locale's first day of the week). */
        fun startOfWeek(now: Long = System.currentTimeMillis()): Calendar =
            Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                while (get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) add(Calendar.DAY_OF_MONTH, -1)
            }

        /**
         * Number of weeks in a row the goal was met. The current week counts once it is met,
         * but an unfinished current week doesn't break the streak.
         */
        fun weekStreak(workouts: List<Workout>, goal: Int): Int {
            if (workouts.isEmpty()) return 0
            val cal = startOfWeek()
            var end = Long.MAX_VALUE
            var streak = 0
            fun count(start: Long, end: Long) = workouts.count { it.date in start until end }
            if (count(cal.timeInMillis, end) >= goal) streak++
            while (true) {
                end = cal.timeInMillis
                cal.add(Calendar.WEEK_OF_YEAR, -1)
                if (count(cal.timeInMillis, end) >= goal) streak++ else break
            }
            return streak
        }

        /** Epley formula for estimated one-rep max. */
        fun epley(s: ExerciseSet): Double =
            if (s.reps <= 1) s.weight else s.weight * (1 + s.reps / 30.0)
    }
}

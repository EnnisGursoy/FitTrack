package com.ennis.fittrack.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * Saves workouts to a JSON file in the app's private storage,
 * so data survives closing and reopening the app.
 */
class WorkoutStorage(context: Context) {

    private val file = File(context.filesDir, "workouts.json")

    fun load(): List<Workout> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { Workout.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(workouts: List<Workout>) {
        val arr = JSONArray()
        workouts.forEach { arr.put(it.toJson()) }
        file.writeText(arr.toString())
    }
}

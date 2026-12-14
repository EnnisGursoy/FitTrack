package com.ennis.fittrack.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException

/**
 * Saves a list of items as JSON in the app's private storage.
 *
 * Two safety rules:
 *  - Writes are atomic: the new file replaces the old one only once it is completely written,
 *    so the app being killed mid-save can't leave a half-written file behind.
 *  - If the file can't be read, it is copied aside (e.g. workouts.json.unreadable-<time>) before
 *    the app carries on, so the next save can never silently wipe the user's history.
 */
class JsonListStorage<T>(
    context: Context,
    private val fileName: String,
    private val toJson: (T) -> JSONObject,
    private val fromJson: (JSONObject) -> T
) {
    private val dir = context.filesDir
    private val file = AtomicFile(File(dir, fileName))

    fun load(): List<T> = synchronized(this) {
        val text = try {
            file.readFully().decodeToString()
        } catch (e: FileNotFoundException) {
            return emptyList() // first launch, nothing saved yet
        }
        try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            val copy = File(dir, "$fileName.unreadable-${System.currentTimeMillis()}")
            runCatching { copy.writeText(text) }
            Log.e("FitTrack", "Couldn't read $fileName; kept a copy at ${copy.name}", e)
            emptyList()
        }
    }

    fun save(items: List<T>) = synchronized(this) {
        val arr = JSONArray()
        items.forEach { arr.put(toJson(it)) }
        val out = file.startWrite()
        try {
            out.write(arr.toString().toByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out) // the previous file is left untouched
            Log.e("FitTrack", "Couldn't save $fileName", e)
        }
    }
}

/** Logged workouts, in workouts.json. */
class WorkoutStorage(context: Context) {
    private val store = JsonListStorage(context, "workouts.json", Workout::toJson, Workout.Companion::fromJson)
    fun load(): List<Workout> = store.load()
    fun save(workouts: List<Workout>) = store.save(workouts)
}

/** Saved routines, in routines.json, separate from logged workouts. */
class RoutineStorage(context: Context) {
    private val store = JsonListStorage(context, "routines.json", Routine::toJson, Routine.Companion::fromJson)
    fun load(): List<Routine> = store.load()
    fun save(routines: List<Routine>) = store.save(routines)
}

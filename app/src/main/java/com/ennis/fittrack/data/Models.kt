package com.ennis.fittrack.data

import org.json.JSONArray
import org.json.JSONObject

/** One set of an exercise, e.g. 10 reps at 135 lbs. */
data class ExerciseSet(
    val reps: Int,
    val weight: Double
) {
    val volume: Double get() = reps * weight

    fun toJson(): JSONObject = JSONObject()
        .put("reps", reps)
        .put("weight", weight)

    companion object {
        fun fromJson(o: JSONObject) = ExerciseSet(
            reps = o.getInt("reps"),
            weight = o.getDouble("weight")
        )
    }
}

/** An exercise performed during a workout, made up of one or more sets. */
data class Exercise(
    val name: String,
    val sets: List<ExerciseSet>
) {
    val volume: Double get() = sets.sumOf { it.volume }

    fun toJson(): JSONObject {
        val arr = JSONArray()
        sets.forEach { arr.put(it.toJson()) }
        return JSONObject().put("name", name).put("sets", arr)
    }

    companion object {
        fun fromJson(o: JSONObject): Exercise {
            val arr = o.getJSONArray("sets")
            return Exercise(
                name = o.getString("name"),
                sets = (0 until arr.length()).map { ExerciseSet.fromJson(arr.getJSONObject(it)) }
            )
        }
    }
}

/** A full workout session. */
data class Workout(
    val id: Long,
    val name: String,
    val date: Long,
    val durationMin: Int,
    val notes: String,
    val exercises: List<Exercise>
) {
    val volume: Double get() = exercises.sumOf { it.volume }
    val totalSets: Int get() = exercises.sumOf { it.sets.size }

    fun toJson(): JSONObject {
        val arr = JSONArray()
        exercises.forEach { arr.put(it.toJson()) }
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("date", date)
            .put("durationMin", durationMin)
            .put("notes", notes)
            .put("exercises", arr)
    }

    companion object {
        fun fromJson(o: JSONObject): Workout {
            val arr = o.getJSONArray("exercises")
            return Workout(
                id = o.getLong("id"),
                name = o.getString("name"),
                date = o.getLong("date"),
                durationMin = o.optInt("durationMin", 0),
                notes = o.optString("notes", ""),
                exercises = (0 until arr.length()).map { Exercise.fromJson(arr.getJSONObject(it)) }
            )
        }
    }
}

/** Best lift recorded for a single exercise. */
data class PersonalRecord(
    val exercise: String,
    val bestWeight: Double,
    val repsAtBest: Int,
    val estimatedOneRepMax: Double,
    val date: Long
)

/** A saved workout plan the user can load into the Log Workout form with one tap. */
data class Routine(
    val id: Long,
    val name: String,
    val exercises: List<Exercise>
) {
    fun toJson(): JSONObject {
        val arr = JSONArray()
        exercises.forEach { arr.put(it.toJson()) }
        return JSONObject().put("id", id).put("name", name).put("exercises", arr)
    }

    companion object {
        fun fromJson(o: JSONObject): Routine {
            val arr = o.getJSONArray("exercises")
            return Routine(
                id = o.getLong("id"),
                name = o.getString("name"),
                exercises = (0 until arr.length()).map { Exercise.fromJson(arr.getJSONObject(it)) }
            )
        }
    }
}

/** How one exercise went in a single workout, used for the progress chart. */
data class ExerciseSession(
    val date: Long,
    val estimatedOneRepMax: Double,
    val bestSet: ExerciseSet,
    val totalSets: Int
)

/** Display unit for weights. Weights are always stored in lbs and converted for display/input. */
enum class WeightUnit(val label: String, val perLb: Double) {
    LBS("lbs", 1.0),
    KG("kg", 0.45359237)
}

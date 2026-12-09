package com.ennis.fittrack.data

/** Demo workouts so the app has something to show on first launch. */
object SampleData {

    private const val DAY = 24L * 60 * 60 * 1000

    fun workouts(): List<Workout> {
        val now = System.currentTimeMillis()
        return listOf(
            Workout(
                id = now - 1,
                name = "Push Day",
                date = now - 1 * DAY,
                durationMin = 55,
                notes = "Felt strong on bench.",
                exercises = listOf(
                    Exercise("Bench Press", listOf(ExerciseSet(8, 155.0), ExerciseSet(6, 175.0), ExerciseSet(4, 185.0))),
                    Exercise("Overhead Press", listOf(ExerciseSet(10, 85.0), ExerciseSet(8, 95.0))),
                    Exercise("Tricep Pushdown", listOf(ExerciseSet(12, 50.0), ExerciseSet(12, 50.0)))
                )
            ),
            Workout(
                id = now - 2,
                name = "Pull Day",
                date = now - 3 * DAY,
                durationMin = 50,
                notes = "",
                exercises = listOf(
                    Exercise("Deadlift", listOf(ExerciseSet(5, 225.0), ExerciseSet(3, 265.0))),
                    Exercise("Barbell Row", listOf(ExerciseSet(10, 115.0), ExerciseSet(8, 135.0))),
                    Exercise("Bicep Curl", listOf(ExerciseSet(12, 30.0), ExerciseSet(10, 35.0)))
                )
            ),
            Workout(
                id = now - 3,
                name = "Leg Day",
                date = now - 5 * DAY,
                durationMin = 60,
                notes = "Squats felt heavy.",
                exercises = listOf(
                    Exercise("Squat", listOf(ExerciseSet(8, 185.0), ExerciseSet(5, 205.0), ExerciseSet(3, 225.0))),
                    Exercise("Leg Press", listOf(ExerciseSet(12, 270.0), ExerciseSet(10, 320.0)))
                )
            ),
            Workout(
                id = now - 4,
                name = "Push Day",
                date = now - 8 * DAY,
                durationMin = 50,
                notes = "",
                exercises = listOf(
                    Exercise("Bench Press", listOf(ExerciseSet(8, 145.0), ExerciseSet(6, 165.0))),
                    Exercise("Overhead Press", listOf(ExerciseSet(10, 80.0)))
                )
            )
        )
    }
}

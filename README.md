# FitTrack 🏋️

A workout tracking app for Android, built with Kotlin and Jetpack Compose for CSC 438 (Fall 2026).

## What it does
FitTrack lets gym-goers log their workouts, look back at their training history, track personal records, and time rest periods between sets, all in one app.

**Target audience:** anyone who lifts weights and wants a simple, fast way to track progress without spreadsheets or paper notebooks.

## Features
- **Home dashboard:** greeting, weekly workouts, weekly minutes, total workouts, total pounds lifted, and recent sessions
- **Log Workout:** name templates (Push/Pull/Leg/Full Body), duration, any number of exercises and sets (reps × weight), notes, and input checks
- **History:** full workout list with search by workout or exercise name
- **Workout Detail:** per-exercise breakdown with set-by-set numbers and volume, plus delete with a confirmation prompt
- **Personal Records:** best lift for every exercise, ranked by estimated 1-rep max (Epley formula)
- **Rest Timer:** circular countdown with 30s–3min presets, pause/reset, and a beep when time is up
- **Data that persists:** workouts are saved to the device as JSON and stay after the app closes
- **Sample data:** one-tap demo data for first launch
- Light and dark mode

## Tech stack
- Kotlin, Jetpack Compose, Material 3
- Navigation Compose: bottom navigation bar plus a detail route with an argument
- MVVM: `WorkoutViewModel` exposes a `StateFlow`, which the UI observes
- Coroutines: file reads and writes happen off the main thread
- Local storage: JSON file in the app's internal storage

## Project structure
```
app/src/main/java/com/ennis/fittrack/
├── MainActivity.kt
├── data/
│   ├── Models.kt            # Workout, Exercise, ExerciseSet, PersonalRecord
│   ├── WorkoutStorage.kt    # JSON save/load
│   ├── WorkoutViewModel.kt  # app state + PR calculation
│   └── SampleData.kt
└── ui/
    ├── FitTrackApp.kt       # navigation + bottom bar
    ├── Format.kt
    ├── theme/Theme.kt
    └── screens/             # Home, History, AddWorkout, WorkoutDetail, Records, Timer
```

## How to run
1. Open Android Studio and choose **File → Open**, then select the `FitTrack` folder.
2. Wait for Gradle sync to finish. The first sync downloads dependencies and can take a few minutes.
3. Start an emulator (API 26 or newer) or plug in a phone.
4. Press **Run ▶**.

Requires Android Studio Ladybug (2024.2) or newer, which bundles JDK 17 or higher.

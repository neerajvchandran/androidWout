# wOutX

wOutX is a native Android workout tracker designed for fast gym logging and offline use. Workout data is stored locally on the device. The app uses Kotlin, Jetpack Compose, MVVM, and Room.

## Product direction

The app supports reusable workout templates and custom workouts, per-set weight and rep logging, set classifications, comments, workout history, and exercise progression. Templates describe planned workouts; recorded sessions preserve what was actually performed.

Settings support kilograms or pounds, system/light/dark appearance, a configurable rest timer, user-directed JSON backup and restore, CSV workout-history export, and confirmed local data reset. Workout and rest timers run locally. Android automatic backup is disabled.

## Personal record indicators

Show a 🔥 PR marker beside the reps for a set that establishes a personal record for that exercise. Compare completed working sets with the exercise's previous recorded performance. Track weight and reps as separate records, and identify which record the marker represents.

The first completed working set for an exercise establishes its starting records and receives the marker. During a workout, if a later set for the same exercise establishes a new high in weight or reps, move the marker to that set and remove it from the earlier PR set in that workout. Do not show the marker for a set that does not establish a new record. PR feedback is informational and must not block saving a set.

## Offline and privacy

Core workout tracking must work without internet access. Workout data stays on the device; the app does not require accounts, authentication, cloud services, or a hosted backend.

## Release identity

The Android application ID is `com.unjobed.woutx`. Google Play release builds must be signed with the release upload key before submission.

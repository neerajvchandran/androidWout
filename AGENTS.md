# AGENTS.md — Offline Workout Tracker

## 1. Project overview

Build a native Android workout-tracking application.

The app is designed for fast, reliable workout logging in the gym. It must support reusable workout templates and fully custom workouts, per-exercise rep targets, per-set logging, comments, workout history, and progression tracking.

This is an offline-first, single-device application. It must not require user accounts, authentication, a hosted backend, cloud database, or internet access for core functionality.

## 2. Core product principles

1. **Fast logging:** entering a set should require as few interactions as reasonably possible.
2. **Offline-first:** core features work without internet.
3. **Local ownership:** workout data is stored on the device.
4. **Templates are plans, not history:** templates contain targets and structure only, never previous performance.
5. **History is factual:** actual weights, reps, set types, timestamps, and comments belong to recorded workout sessions.
6. **Non-judgmental feedback:** rep-range feedback informs the user; it must never block saving or force a change.
7. **User control:** users can edit or delete their own templates, exercises, workouts, and logged sets.

## 3. Technology stack

Use the following stack unless a clear technical reason requires a documented change:

- Language: Kotlin
- UI: Jetpack Compose
- IDE/build: Android Studio and Gradle
- Architecture: MVVM with repository pattern
- Local persistence: Room (SQLite)
- Asynchronous work: Kotlin Coroutines and Flow
- Navigation: Jetpack Navigation for Compose
- Dependency injection: start with constructor/manual injection; introduce Hilt only if project complexity justifies it
- Charts: use a maintained Compose-compatible chart library only when progression charts are implemented

Do not add a server, Supabase, Firebase, remote database, analytics SDK, or authentication dependency.

## 4. Main navigation

Use a simple bottom navigation structure:

- Home
- Routines
- History
- Progress

Settings can be reached from the home screen or a top-bar settings icon.

## 5. Functional requirements

### 5.1 Exercise library

Users can:

- Add custom exercises.
- Edit and delete exercises.
- Search exercises by name.
- Categorise exercises by muscle group and equipment.
- Optionally add exercise instructions or notes.

Suggested muscle groups include chest, back, shoulders, biceps, triceps, legs, calves, and abs. Categories must be user-editable or extensible.

An exercise may be used in many templates and workouts. Avoid duplicating the exercise's identity unnecessarily.

### 5.2 Workout templates

Users can:

- Create, rename, edit, delete, and duplicate templates.
- Add exercises and reorder them.
- Set planned working-set count per exercise.
- Set a target minimum and maximum rep count per exercise.
- Add optional exercise instructions.

A template stores planned structure only. It must not store or automatically copy:

- Previous workout weights.
- Previous repetitions performed.
- Previous completed-set records.
- Previous workout comments.
- Previous workout dates or duration.

Example template:

| Exercise | Planned working sets | Target reps |
|---|---:|---:|
| Machine Chest Press | 2 | 6–8 |
| Machine Shoulder Press | 2 | 8–10 |
| Cable Lateral Raise | 2 | 10–15 |

When a workout starts from a template, create a new independent workout session and copy the planned exercise configuration into that session. Do not mutate the saved template when the session is edited.

### 5.3 Starting workouts

Support two equally valid ways to start a workout:

**A. From a template**
- Select a saved template.
- Create a new workout session using its planned exercises, set counts, and rep targets.
- Allow exercises to be added, removed, or reordered in the active session without changing the source template.

**B. Custom workout**
- Start a blank workout without selecting a template.
- Add exercises from the exercise library.
- Configure an optional rep range and planned set count for each exercise.
- Allow the user to log sets even if no rep target is configured.

A workout must never require a template.

### 5.4 Active workout and set logging

For each exercise in a workout, support:

- Exercise name.
- Optional target rep range.
- Planned working-set count.
- Add/remove set.
- Weight entry.
- Actual repetitions entry.
- Set classification.
- Completion status.
- Individual set comment.

Set classifications should include:

- Warm-up
- Working
- Drop set
- Back-off
- Failure
- Other/custom, if practical

Do not assume all sets are working sets. Rep-range feedback should be based on the configured target for the exercise, while the UI should make the set classification clear.

Users must be able to save sets below or above the target range. Never reject a set because its reps are outside the target.

### 5.5 Rep-range feedback

Compare actual repetitions with the exercise's target range:

- Below minimum: “Below target”
- Within inclusive minimum and maximum: “Within target”
- Above maximum: “Above target”
- No target configured: show no range feedback

Example: target 6–8 reps.
- 4 or 5 → Below target
- 6, 7, or 8 → Within target
- 9 or more → Above target

Show feedback promptly after reps are entered. Keep it neutral and informational. Do not automatically recommend changing weight unless a separately configured progression feature is implemented.

The rep target belongs to the active workout exercise configuration. It can originate from a template or be entered manually for a custom workout.

### 5.6 Comments and notes

Support two separate comment levels:

**Set-level comment**
- Belongs to an individual logged set.
- Example: “Felt unstable on final reps.”

**Workout-level comment**
- Belongs to the entire workout session.
- Example: “Good session overall; reduced shoulder press weight.”

Both must be saved with the workout and viewable/editable from workout history.

### 5.7 Saving and finishing workouts

- Persist workout data locally.
- Save changes during the workout so accidental app closure does not lose logged sets.
- Support an active/in-progress workout state.
- Allow the user to finish a workout.
- Record start time and finish time; duration may be calculated from these.
- Allow completed workout details to be viewed later.
- Avoid silently discarding an in-progress workout.

### 5.8 Workout history and calendar

Provide a dedicated History tab.

Users can:

- Browse previous workouts by date.
- View a calendar interface organised by year, month, and day.
- Select a date on the calendar to view the workout or workouts recorded on that day.
- Clearly indicate dates that contain saved workouts.
- Navigate between months and return to the current date.
- Open a workout to inspect its exercises and sets.
- See actual weight and repetitions.
- See set classifications and comments.
- See workout-level comments.
- Edit or delete a recorded workout, with a clear confirmation for destructive actions.

The calendar is date-based. The user does not need to see or select times. Store timestamps internally if useful for ordering and duration, but the calendar and history browsing experience should focus on dates.

Also provide exercise-specific history lookup:

- Allow the user to select or search for an exercise.
- Show every recorded workout session containing that exercise, newest or oldest first.
- For each occurrence, show the workout date and the actual sets, weights, repetitions, set classifications, and relevant comments.
- Allow opening the full workout from an exercise-history entry.
- Support filtering or choosing a date range if practical.

History must show what was actually performed, not template targets presented as actual performance.

### 5.9 Exercise progression and graphs

Provide exercise-specific historical views, including:

- Previous sessions containing the exercise.
- Actual weight and repetitions per set.
- Working-set performance.
- Personal bests where clearly defined.
- Progression charts.

Provide a graph for an individual exercise so the user can understand progression over time. At minimum, support plotting actual performance against workout date. Where practical, allow the user to choose what to plot, such as:

- Weight used for a selected set or best working set.
- Repetitions.
- Estimated strength / estimated 1RM, only if the formula and limitations are explained.

Do not combine incomparable sets or set types without clearly labelling the selection. Make the graph's metric and selection rule visible. Historical values must come from saved workout sessions. Do not derive historical performance from templates.

### 5.10 Optional progression rules

Allow a user to configure a progression rule per exercise, such as:

- Target rep range: 6–8.
- Number of qualifying working sets: 2.
- Condition: both working sets reach 8 reps.
- Informational suggestion: consider increasing weight next time.

This feature must be optional, configurable, and non-blocking. Do not automatically change the user's prescribed weight.

### 5.11 Dashboard

Show useful at-a-glance information:

- Start workout action.
- Saved templates.
- Recent workout.
- Weekly workout count.
- Recently trained exercises.
- Recent personal records, if supported.

Avoid clutter and prioritise starting/logging a workout.

### 5.12 Settings and data management

Support:

- Kilograms/pounds preference.
- Light/dark/system theme.
- Optional rest timer.
- Optional workout timer.
- Export and import local backups.
- CSV export of workout history where practical.
- Clear/reset app data with confirmation.

Backups should be user-initiated initially. Explain that uninstalling the app or losing the device can remove local data unless a backup exists.

## 6. Data model guidance

Use Room entities and relations. A suggested conceptual model:

- `Exercise`: canonical exercise identity, name, category, equipment, optional description.
- `WorkoutTemplate`: template identity, name, optional description.
- `TemplateExercise`: template-to-exercise relation, order, planned working-set count, optional target min/max reps, optional instructions.
- `WorkoutSession`: date, start/end timestamps, status, source template ID (nullable), workout-level comment.
- `WorkoutExercise`: session-to-exercise relation, order, exercise name/identity snapshot as needed, target min/max reps snapshot, planned set count.
- `WorkoutSet`: workout exercise ID, set order, weight, actual reps, set type, completion state, individual comment.

Important data integrity rules:

1. A workout session can exist without a template.
2. A template can be edited or deleted without corrupting historical workout records.
3. Historical workout exercise records should preserve the exercise label and target range used at the time, even if the template or exercise library entry later changes.
4. A template must never be used as a storage location for actual performance.
5. Use stable IDs and foreign keys appropriately.
6. Handle deletion deliberately; do not accidentally cascade-delete workout history when a template is deleted.
7. Store weights consistently and handle unit display/conversion carefully.
8. Use database migrations for schema changes; do not use destructive migrations in normal releases.

## 7. UI/UX requirements

- Design for one-handed use between gym sets.
- Use large, clear touch targets.
- Make weight and rep entry fast.
- Keep the target rep range visible while logging.
- Show actual reps separately from target reps.
- Visually distinguish warm-up, working, drop, and other set types.
- Provide clear save/completion states.
- Support dark theme.
- Avoid unnecessary animations and excessive screens.
- Use accessible labels, contrast, and scalable text.
- Do not use colour as the only way to communicate rep-range status.

## 8. Privacy and networking

- Core application functionality must work in airplane mode.
- Do not request internet permission unless a later, explicitly approved feature genuinely needs it.
- Do not add sign-in, account creation, authentication, cloud sync, remote backup, telemetry, or advertising.
- Keep workout data on the device.
- Do not transmit workout data to third parties.

## 9. Development workflow for coding agents

Before making changes:

1. Inspect the existing project structure and current implementation.
2. Read this file and follow its requirements.
3. Identify the smallest coherent implementation step.
4. Avoid replacing working code or changing the architecture without a reason.

When implementing:

- Build in small, testable increments.
- Keep UI, state, business logic, and persistence separated.
- Use ViewModels and observable state appropriately.
- Use repositories for data access.
- Validate user input, including non-negative weight and sensible rep values.
- Handle empty states, loading states, and errors.
- Preserve existing functionality.
- Do not invent dependencies or APIs; check official documentation and current dependency versions when necessary.
- Do not add cloud services or authentication.

After changes:

- Run relevant unit tests and Android build/tests where available.
- Fix compilation errors and regressions.
- Summarise files changed, behaviour added, tests run, and any remaining limitations.
- If unable to run a test, state that clearly rather than claiming it passed.

## 10. Suggested implementation order

1. Create Android project and establish Compose navigation/theme.
2. Add Room database and exercise library.
3. Implement workout template creation/editing.
4. Implement custom workout creation.
5. Implement active workout and set logging.
6. Implement rep-range feedback.
7. Add set-level and workout-level comments.
8. Add workout persistence and history.
9. Add exercise progression views and charts.
10. Add optional progression rules.
11. Add dashboard, settings, backup/restore, and polish.

## 11. Definition of done for the first usable version

The first usable version must allow a user to:

1. Open the app without signing in.
2. Create and manage exercises.
3. Create a template containing exercises, planned sets, and rep ranges.
4. Start a workout from that template.
5. Start a separate custom workout without a template.
6. Log weight, actual reps, and set classification for each set.
7. Receive below/within/above target feedback when a rep range exists.
8. Add comments to individual sets and to the entire workout.
9. Save and reopen workout history.
10. Browse workout dates using a calendar and open workouts for a selected date.
11. Select an exercise and view its complete recorded history.
12. View a progression graph for an individual exercise.
13. Close and reopen the app without losing saved workout data.
14. Use all core functionality without internet.

Do not treat cloud sync, multiple users, authentication, or a hosted backend as requirements.

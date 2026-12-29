package com.example.woutx.data.repository

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import com.example.woutx.data.database.AppDatabase
import com.example.woutx.data.model.Exercise
import com.example.woutx.data.model.ExercisePR
import com.example.woutx.data.model.SessionStatus
import com.example.woutx.data.model.SetType
import com.example.woutx.data.model.TemplateExercise
import com.example.woutx.data.model.WorkoutExercise
import com.example.woutx.data.model.WorkoutSession
import com.example.woutx.data.model.WorkoutSet
import com.example.woutx.data.model.WorkoutTemplate
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.ZoneId
import java.nio.charset.StandardCharsets

class LocalDataExportManager(
    private val resolver: ContentResolver,
    private val database: AppDatabase
) {
    suspend fun clearWorkoutData() {
        database.withTransaction {
            database.workoutDao().clearSessions()
            database.templateDao().clearTemplates()
            database.exercisePRDao().clearPRs()
            database.exerciseDao().clearExercises()
        }
    }

    suspend fun exportBackup(uri: Uri) {
        val payload = database.withTransaction {
            val exercises = database.exerciseDao().getAllExercisesOnce()
            val templates = database.templateDao().getAllTemplatesWithExercisesOnce()
            val sessions = database.workoutDao().getAllSessionsOnce()
            val prs = database.exercisePRDao().getAllPRsOnce()
            JSONObject()
                .put("format", "woutx-local-backup")
                .put("version", BACKUP_VERSION)
                .put("exercises", JSONArray().apply { exercises.forEach { put(it.toJson()) } })
                .put("templates", JSONArray().apply {
                    templates.forEach { item ->
                        put(JSONObject()
                            .put("template", item.template.toJson())
                            .put("exercises", JSONArray().apply {
                                item.templateExercises.forEach { put(it.templateExercise.toJson()) }
                            }))
                    }
                })
                .put("sessions", JSONArray().apply {
                    sessions.forEach { item ->
                        put(JSONObject()
                            .put("session", item.session.toJson())
                            .put("exercises", JSONArray().apply {
                                item.exercises.forEach { exercise ->
                                    put(JSONObject()
                                        .put("workoutExercise", exercise.workoutExercise.toJson())
                                        .put("sets", JSONArray().apply { exercise.sets.forEach { put(it.toJson()) } }))
                                }
                            }))
                    }
                })
                .put("personalRecords", JSONArray().apply { prs.forEach { put(it.toJson()) } })
        }
        resolver.openOutputStream(uri, "wt")?.bufferedWriter(StandardCharsets.UTF_8)?.use { it.write(payload.toString(2)) }
            ?: error("Could not open the selected backup file for writing.")
    }

    suspend fun importBackup(uri: Uri) {
        val raw = resolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }
            ?: error("Could not open the selected backup file.")
        val root = JSONObject(raw)
        require(root.optString("format") == "woutx-local-backup") { "This file is not a wOutX backup." }
        require(root.optInt("version") == BACKUP_VERSION) { "This wOutX backup version is not supported." }

        val exercises = root.getJSONArray("exercises").objects().map { it.toExercise() }
        val templates = root.getJSONArray("templates").objects().map { item ->
            item.getJSONObject("template").toTemplate() to item.getJSONArray("exercises").objects().map { it.toTemplateExercise() }
        }
        val sessions = root.getJSONArray("sessions").objects().map { item ->
            val session = item.getJSONObject("session").toSession()
            val exercises = item.getJSONArray("exercises").objects().map { exerciseItem ->
                exerciseItem.getJSONObject("workoutExercise").toWorkoutExercise() to
                    exerciseItem.getJSONArray("sets").objects().map { it.toWorkoutSet() }
            }
            session to exercises
        }
        val prs = root.getJSONArray("personalRecords").objects().map { it.toPR() }

        val exerciseIds = exercises.map { it.id }.toSet()
        require(exerciseIds.size == exercises.size && exercises.all { it.id > 0 }) { "Backup contains invalid exercise IDs." }
        val templateIds = templates.map { it.first.id }
        val templateExerciseIds = templates.flatMap { it.second }.map { it.id }
        require(templateIds.size == templateIds.toSet().size && templateIds.all { it > 0 }) { "Backup contains invalid template IDs." }
        require(templateExerciseIds.all { it > 0 } && templateExerciseIds.size == templateExerciseIds.toSet().size) {
            "Backup contains invalid template exercise IDs."
        }
        require(templates.all { (template, items) ->
            items.all {
                it.templateId == template.id && it.exerciseId in exerciseIds && it.plannedWorkingSets > 0 &&
                    ((it.targetMinReps == null && it.targetMaxReps == null) ||
                        (it.targetMinReps != null && it.targetMaxReps != null && it.targetMinReps > 0 && it.targetMinReps <= it.targetMaxReps))
            }
        }) {
            "Backup contains template references to missing exercises."
        }
        val sessionIds = sessions.map { it.first.id }
        val workoutExerciseIds = sessions.flatMap { it.second }.map { it.first.id }
        val setIds = sessions.flatMap { session -> session.second.flatMap { it.second } }.map { it.id }
        require(sessionIds.all { it > 0 } && sessionIds.size == sessionIds.toSet().size) { "Backup contains invalid workout IDs." }
        require(workoutExerciseIds.all { it > 0 } && workoutExerciseIds.size == workoutExerciseIds.toSet().size) {
            "Backup contains invalid workout exercise IDs."
        }
        require(setIds.all { it > 0 } && setIds.size == setIds.toSet().size) { "Backup contains invalid set IDs." }
        require(sessions.all { (session, items) ->
            session.id > 0 && items.all { (exercise, sets) ->
                exercise.sessionId == session.id && exercise.exerciseId in exerciseIds &&
                    exercise.plannedWorkingSets > 0 && sets.all { it.workoutExerciseId == exercise.id }
            }
        }) { "Backup contains invalid workout references." }
        val prExerciseIds = prs.map { it.exerciseId }
        require(prExerciseIds.all { it in exerciseIds } && prExerciseIds.size == prExerciseIds.toSet().size) {
            "Backup contains personal records for missing or repeated exercises."
        }

        database.withTransaction {
            database.workoutDao().clearSessions()
            database.templateDao().clearTemplates()
            database.exercisePRDao().clearPRs()
            database.exerciseDao().clearExercises()

            exercises.forEach { database.exerciseDao().insertExercise(it) }
            templates.forEach { (template, items) ->
                database.templateDao().insertTemplate(template)
                if (items.isNotEmpty()) database.templateDao().insertTemplateExercises(items)
            }
            sessions.forEach { (session, items) ->
                database.workoutDao().insertSession(session)
                items.forEach { (exercise, sets) ->
                    database.workoutDao().insertWorkoutExercise(exercise)
                    if (sets.isNotEmpty()) sets.forEach { database.workoutDao().insertWorkoutSet(it) }
                }
            }
            prs.forEach { database.exercisePRDao().insertOrUpdatePR(it) }
        }
    }

    suspend fun exportHistoryCsv(uri: Uri) {
        val sessions = database.workoutDao().getAllSessionsOnce()
            .filter { it.session.status == SessionStatus.COMPLETED }
            .sortedBy { it.session.startTime }
        resolver.openOutputStream(uri, "wt")?.let { stream ->
            BufferedWriter(OutputStreamWriter(stream, StandardCharsets.UTF_8)).use { writer ->
                writer.appendLine("workout_date,workout_name,exercise,set_number,set_type,weight_kg,reps,set_comment,workout_comment")
                sessions.forEach { item ->
                    item.exercises.sortedBy { it.workoutExercise.orderIndex }.forEach { exercise ->
                        exercise.sets.filter { it.isCompleted }.sortedBy { it.setOrder }.forEach { set ->
                            writer.appendLine(listOf(
                                csv(Instant.ofEpochMilli(item.session.startTime).atZone(ZoneId.systemDefault()).toLocalDate().toString()),
                                csv(item.session.name),
                                csv(exercise.workoutExercise.exerciseName),
                                csv(set.setOrder.toString()),
                                csv(set.setType.displayName),
                                csv(set.weightKg.toString()),
                                csv(set.actualReps.toString()),
                                csv(set.comment.orEmpty()),
                                csv(item.session.workoutComment.orEmpty())
                            ).joinToString(","))
                        }
                    }
                }
            }
        } ?: error("Could not open the selected CSV file for writing.")
    }

    private fun csv(value: String): String = csvCell(value)

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun JSONObject.putNullable(key: String, value: Any?): JSONObject = put(key, value ?: JSONObject.NULL)
    private fun JSONObject.nullableString(key: String): String? = if (isNull(key)) null else optString(key)
    private fun JSONObject.nullableInt(key: String): Int? = if (isNull(key)) null else optInt(key)
    private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else optLong(key)

    private fun Exercise.toJson() = JSONObject().put("id", id).put("name", name).put("category", category)
        .put("equipment", equipment).putNullable("notes", notes).put("isCustom", isCustom)
    private fun JSONObject.toExercise() = Exercise(getLong("id"), getString("name"), getString("category"), getString("equipment"), nullableString("notes"), optBoolean("isCustom", true))

    private fun WorkoutTemplate.toJson() = JSONObject().put("id", id).put("name", name).putNullable("notes", notes)
    private fun JSONObject.toTemplate() = WorkoutTemplate(getLong("id"), getString("name"), nullableString("notes"))

    private fun TemplateExercise.toJson() = JSONObject().put("id", id).put("templateId", templateId).put("exerciseId", exerciseId)
        .put("orderIndex", orderIndex).put("plannedWorkingSets", plannedWorkingSets)
        .putNullable("targetMinReps", targetMinReps).putNullable("targetMaxReps", targetMaxReps).putNullable("instructions", instructions)
    private fun JSONObject.toTemplateExercise() = TemplateExercise(
        getLong("id"), getLong("templateId"), getLong("exerciseId"), getInt("orderIndex"), getInt("plannedWorkingSets"),
        nullableInt("targetMinReps"), nullableInt("targetMaxReps"), nullableString("instructions")
    )

    private fun WorkoutSession.toJson() = JSONObject().put("id", id).put("name", name).put("startTime", startTime)
        .putNullable("endTime", endTime).put("status", status.name).putNullable("sourceTemplateId", sourceTemplateId)
        .putNullable("workoutComment", workoutComment)
    private fun JSONObject.toSession() = WorkoutSession(
        getLong("id"), getString("name"), getLong("startTime"), nullableLong("endTime"),
        SessionStatus.valueOf(getString("status")), nullableLong("sourceTemplateId"), nullableString("workoutComment")
    )

    private fun WorkoutExercise.toJson() = JSONObject().put("id", id).put("sessionId", sessionId).put("exerciseId", exerciseId)
        .put("exerciseName", exerciseName).put("orderIndex", orderIndex).putNullable("targetMinReps", targetMinReps)
        .putNullable("targetMaxReps", targetMaxReps).put("plannedWorkingSets", plannedWorkingSets).putNullable("instructions", instructions)
    private fun JSONObject.toWorkoutExercise() = WorkoutExercise(
        getLong("id"), getLong("sessionId"), getLong("exerciseId"), getString("exerciseName"), getInt("orderIndex"),
        nullableInt("targetMinReps"), nullableInt("targetMaxReps"), getInt("plannedWorkingSets"), nullableString("instructions")
    )

    private fun WorkoutSet.toJson() = JSONObject().put("id", id).put("workoutExerciseId", workoutExerciseId).put("setOrder", setOrder)
        .put("weightKg", weightKg).put("actualReps", actualReps).put("setType", setType.name).put("isCompleted", isCompleted)
        .putNullable("comment", comment).put("isPR", isPR).putNullable("prType", prType)
    private fun JSONObject.toWorkoutSet() = WorkoutSet(
        getLong("id"), getLong("workoutExerciseId"), getInt("setOrder"), getDouble("weightKg"), getInt("actualReps"),
        SetType.valueOf(getString("setType")), optBoolean("isCompleted"), nullableString("comment"), optBoolean("isPR"), nullableString("prType")
    )

    private fun ExercisePR.toJson() = JSONObject().put("exerciseId", exerciseId).put("maxWeightKg", maxWeightKg)
        .put("maxReps", maxReps).put("maxRepsAtMaxWeight", maxRepsAtMaxWeight).put("maxVolumeKg", maxVolumeKg)
        .put("maxEstimated1RM", maxEstimated1RM).put("achievedAtTimestamp", achievedAtTimestamp)
    private fun JSONObject.toPR() = ExercisePR(
        getLong("exerciseId"), getDouble("maxWeightKg"), optInt("maxReps"), optInt("maxRepsAtMaxWeight"),
        getDouble("maxVolumeKg"), getDouble("maxEstimated1RM"), getLong("achievedAtTimestamp")
    )

    companion object {
        private const val BACKUP_VERSION = 1
    }
}

internal fun csvCell(value: String): String {
    val safeValue = if (value.dropWhile { it.isWhitespace() || it.code <= 0x20 }
            .firstOrNull() in setOf('=', '+', '-', '@')) {
        "'$value"
    } else {
        value
    }
    return "\"${safeValue.replace("\"", "\"\"")}\""
}

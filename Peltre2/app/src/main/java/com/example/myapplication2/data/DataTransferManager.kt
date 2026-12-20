package com.example.myapplication2.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Handles JSON export and import of custom exercises, muscle target volume programs,
 * and workout history across devices via Storage Access Framework URIs.
 */
class DataTransferManager(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    companion object {
        private const val TYPE_EXERCISES = "peltre_exercises"
        private const val TYPE_PROGRAM = "peltre_program"
        private const val TYPE_HISTORY = "peltre_history"
        private const val BASE_EXERCISE_MAX_ID = 23L
    }

    data class ExerciseMuscleDto(
        val imageResName: String,
        val name: String,
        val percentage: Int
    )

    data class ExerciseDto(
        val name: String,
        val imageResName: String,
        val imageBase64: String? = null,
        val muscles: List<ExerciseMuscleDto> = emptyList()
    )

    data class ExercisesPayload(
        val type: String = TYPE_EXERCISES,
        val version: Int = 1,
        val exercises: List<ExerciseDto>? = null
    )

    data class ProgramMuscleDto(
        val imageResName: String,
        val name: String,
        val targetVolume: Float
    )

    data class ProgramPayload(
        val type: String = TYPE_PROGRAM,
        val version: Int = 1,
        val muscles: List<ProgramMuscleDto>? = null
    )

    data class HistorySetDto(
        val exerciseName: String,
        val exerciseImageResName: String,
        val date: Long,
        val reps: Int,
        val weight: Float
    )

    data class HistoryPayload(
        val type: String = TYPE_HISTORY,
        val version: Int = 1,
        val sets: List<HistorySetDto>? = null
    )

    suspend fun getAddedExercisesCount(): Int = withContext(Dispatchers.IO) {
        db.exerciseDao().getAllExercises().first().count { it.id > BASE_EXERCISE_MAX_ID }
    }

    suspend fun exportExercises(uri: Uri, includeBase: Boolean = false): String = withContext(Dispatchers.IO) {
        val allExercises = db.exerciseDao().getAllExercises().first()
        val selected = if (includeBase) allExercises else allExercises.filter { it.id > BASE_EXERCISE_MAX_ID }
        val musclesById = db.muscleDao().getAllMuscles().first().associateBy { it.id }

        val dtos = selected.map { ex ->
            val refs = db.exerciseDao().getMusclesForExercise(ex.id)
                .filter { it.percentage > 0 }
                .mapNotNull { ref ->
                    musclesById[ref.muscleId]?.let { muscle ->
                        ExerciseMuscleDto(muscle.imageResName, muscle.name, ref.percentage)
                    }
                }
            val encodedImage = encodeCustomImageIfPresent(ex.imageResName)
            val portableResName = if (ex.imageResName.startsWith("content://") || ex.imageResName.startsWith("file://")) {
                "defaultstatusicon"
            } else {
                ex.imageResName
            }
            ExerciseDto(
                name = ex.name,
                imageResName = portableResName,
                imageBase64 = encodedImage,
                muscles = refs
            )
        }

        writeJson(uri, ExercisesPayload(exercises = dtos))
        "Exportados ${dtos.size} ejercicios"
    }

    suspend fun importExercises(uri: Uri): String = withContext(Dispatchers.IO) {
        val json = readText(uri)
        val payload = gson.fromJson(json, ExercisesPayload::class.java)
            ?: throw IllegalArgumentException("Archivo JSON vacío o inválido")
        if (payload.type != TYPE_EXERCISES || payload.exercises == null) {
            throw IllegalArgumentException("El archivo no es una exportación de Ejercicios de Peltre")
        }

        val allMuscles = db.muscleDao().getAllMuscles().first()
        val musclesByRes = allMuscles.associateBy { it.imageResName.trim().lowercase() }
        val musclesByName = allMuscles.associateBy { it.name.trim().lowercase() }
        val existingNames = db.exerciseDao().getAllExercises().first()
            .map { it.name.trim().lowercase() }
            .toMutableSet()

        var imported = 0
        var skipped = 0

        for (dto in payload.exercises) {
            val cleanName = dto.name.trim()
            if (cleanName.isEmpty()) continue

            if (!existingNames.add(cleanName.lowercase())) {
                skipped++
                continue
            }

            val resolvedImage = resolveImportedImage(dto.imageResName, dto.imageBase64)
            val newId = db.exerciseDao().insertExercise(
                Exercise(name = cleanName, imageResName = resolvedImage)
            )

            for (mDto in dto.muscles) {
                val targetMuscle = musclesByRes[mDto.imageResName.trim().lowercase()]
                    ?: musclesByName[mDto.name.trim().lowercase()]
                if (targetMuscle != null && mDto.percentage > 0) {
                    db.exerciseDao().insertExerciseMuscleCrossRef(
                        ExerciseMuscleCrossRef(newId, targetMuscle.id, mDto.percentage.coerceIn(1, 100))
                    )
                }
            }
            imported++
        }

        "Importados $imported ejercicios ($skipped ya existían)"
    }

    suspend fun exportProgram(uri: Uri): String = withContext(Dispatchers.IO) {
        val muscles = db.muscleDao().getAllMuscles().first()
        val payload = ProgramPayload(
            muscles = muscles.map { ProgramMuscleDto(it.imageResName, it.name, it.targetVolume) }
        )
        writeJson(uri, payload)
        "Exportado programa (${muscles.size} músculos)"
    }

    suspend fun importProgram(uri: Uri): String = withContext(Dispatchers.IO) {
        val json = readText(uri)
        val payload = gson.fromJson(json, ProgramPayload::class.java)
            ?: throw IllegalArgumentException("Archivo JSON vacío o inválido")
        if (payload.type != TYPE_PROGRAM || payload.muscles == null) {
            throw IllegalArgumentException("El archivo no es una exportación de Programa de Peltre")
        }

        val allMuscles = db.muscleDao().getAllMuscles().first()
        val musclesByRes = allMuscles.associateBy { it.imageResName.trim().lowercase() }
        val musclesByName = allMuscles.associateBy { it.name.trim().lowercase() }

        var updated = 0
        for (dto in payload.muscles) {
            val existing = musclesByRes[dto.imageResName.trim().lowercase()]
                ?: musclesByName[dto.name.trim().lowercase()]
            if (existing != null && dto.targetVolume > 0f) {
                db.muscleDao().insertMuscle(existing.copy(targetVolume = dto.targetVolume))
                updated++
            }
        }

        "Programa importado ($updated músculos actualizados)"
    }

    suspend fun exportHistory(uri: Uri): String = withContext(Dispatchers.IO) {
        val sets = db.workoutSetDao().getAllWorkoutSets().first()
        val exercisesById = db.exerciseDao().getAllExercises().first().associateBy { it.id }

        val dtos = sets.map { set ->
            val ex = exercisesById[set.exerciseId]
            val portableImg = ex?.imageResName?.takeUnless {
                it.startsWith("content://") || it.startsWith("file://")
            } ?: "defaultstatusicon"
            HistorySetDto(
                exerciseName = ex?.name ?: "Desconocido",
                exerciseImageResName = portableImg,
                date = set.date,
                reps = set.reps,
                weight = set.weight
            )
        }

        writeJson(uri, HistoryPayload(sets = dtos))
        "Exportadas ${dtos.size} series al historial"
    }

    suspend fun importHistory(uri: Uri): String = withContext(Dispatchers.IO) {
        val json = readText(uri)
        val payload = gson.fromJson(json, HistoryPayload::class.java)
            ?: throw IllegalArgumentException("Archivo JSON vacío o inválido")
        if (payload.type != TYPE_HISTORY || payload.sets == null) {
            throw IllegalArgumentException("El archivo no es una exportación de Historial de Peltre")
        }

        val exercisesByName = db.exerciseDao().getAllExercises().first()
            .associateBy { it.name.trim().lowercase() }
            .toMutableMap()

        val existingKeys = db.workoutSetDao().getAllWorkoutSets().first()
            .map { "${it.exerciseId}|${it.date}|${it.reps}|${it.weight}" }
            .toMutableSet()

        var imported = 0
        var skipped = 0
        var createdExercises = 0

        for (dto in payload.sets) {
            val cleanName = dto.exerciseName.trim()
            if (cleanName.isEmpty()) continue

            var exercise = exercisesByName[cleanName.lowercase()]
            if (exercise == null) {
                val drawableExists = context.resources.getIdentifier(
                    dto.exerciseImageResName, "drawable", context.packageName
                ) != 0
                val imgRes = if (drawableExists) dto.exerciseImageResName else "defaultstatusicon"
                val newId = db.exerciseDao().insertExercise(
                    Exercise(name = cleanName, imageResName = imgRes)
                )
                exercise = Exercise(id = newId, name = cleanName, imageResName = imgRes)
                exercisesByName[cleanName.lowercase()] = exercise
                createdExercises++
            }

            val key = "${exercise.id}|${dto.date}|${dto.reps}|${dto.weight}"
            if (!existingKeys.add(key)) {
                skipped++
                continue
            }

            db.workoutSetDao().insertWorkoutSet(
                WorkoutSet(
                    exerciseId = exercise.id,
                    date = dto.date,
                    reps = dto.reps,
                    weight = dto.weight
                )
            )
            imported++
        }

        val extra = if (createdExercises > 0) ", $createdExercises ejercicios creados" else ""
        "Importadas $imported series ($skipped duplicadas omitidas$extra)"
    }

    private fun writeJson(uri: Uri, data: Any) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(gson.toJson(data).toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("No se pudo escribir en el archivo seleccionado")
    }

    private fun readText(uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado")
    }

    private fun encodeCustomImageIfPresent(imageResName: String): String? {
        if (!imageResName.startsWith("content://") && !imageResName.startsWith("file://")) {
            return null
        }
        return try {
            context.contentResolver.openInputStream(Uri.parse(imageResName))?.use { stream ->
                val original = BitmapFactory.decodeStream(stream) ?: return null
                val maxDim = 512
                val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height))
                val bmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        original,
                        (original.width * scale).toInt().coerceAtLeast(1),
                        (original.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    original
                }
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                if (bmp !== original) bmp.recycle()
                original.recycle()
                Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveImportedImage(imageResName: String, imageBase64: String?): String {
        if (!imageBase64.isNullOrBlank()) {
            try {
                val bytes = Base64.decode(imageBase64, Base64.DEFAULT)
                val dir = File(context.filesDir, "imported_exercises").apply { mkdirs() }
                val file = File(dir, "ex_${UUID.randomUUID()}.jpg")
                FileOutputStream(file).use { it.write(bytes) }
                return Uri.fromFile(file).toString()
            } catch (_: Exception) {
                // Fall back to drawable name if image decoding fails
            }
        }
        val resId = context.resources.getIdentifier(imageResName, "drawable", context.packageName)
        return if (resId != 0) imageResName else "defaultstatusicon"
    }
}

fun ComponentActivity.launchDataTransfer(block: suspend () -> String) {
    lifecycleScope.launch {
        try {
            val message = block()
            Toast.makeText(this@launchDataTransfer, message, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(
                this@launchDataTransfer,
                "Error: ${e.message ?: "archivo inválido"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import com.example.myapplication2.data.Exercise
import com.example.myapplication2.data.ExerciseMuscleCrossRef
import com.example.myapplication2.data.WorkoutSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class HistoryItem {
    data class Header(val dateString: String) : HistoryItem()
    data class SetItem(val workoutSet: WorkoutSet) : HistoryItem()
}

class DetailViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)

    private val _exercise = MutableStateFlow<Exercise?>(null)
    val exercise: StateFlow<Exercise?> = _exercise

    private val _historyItems = MutableStateFlow<List<HistoryItem>>(emptyList())
    val historyItems: StateFlow<List<HistoryItem>> = _historyItems

    private val _musclesCrossRefs = MutableStateFlow<List<ExerciseMuscleCrossRef>>(emptyList())
    val musclesCrossRefs: StateFlow<List<ExerciseMuscleCrossRef>> = _musclesCrossRefs

    private val _allMuscles = MutableStateFlow<List<com.example.myapplication2.data.Muscle>>(emptyList())
    val allMuscles: StateFlow<List<com.example.myapplication2.data.Muscle>> = _allMuscles

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    fun loadExerciseData(exerciseId: Long) {
        viewModelScope.launch {
            _exercise.value = db.exerciseDao().getExerciseById(exerciseId)

            db.workoutSetDao().getWorkoutSetsForExercise(exerciseId).collect { sets ->
                val grouped = sets.groupBy { dateFormat.format(Date(it.date)) }
                val newHistoryList = mutableListOf<HistoryItem>()
                for ((dateStr, daySets) in grouped) {
                    newHistoryList.add(HistoryItem.Header(dateStr))
                    for (set in daySets) {
                        newHistoryList.add(HistoryItem.SetItem(set))
                    }
                }
                _historyItems.value = newHistoryList
            }
        }
        viewModelScope.launch {
            _musclesCrossRefs.value = db.exerciseDao().getMusclesForExercise(exerciseId)
        }
        viewModelScope.launch {
            db.muscleDao().getAllMuscles().collect { muscles ->
                _allMuscles.value = muscles
            }
        }
    }

    fun addWorkoutSet(exerciseId: Long, reps: Int, weight: Float) {
        viewModelScope.launch {
            val set = WorkoutSet(
                exerciseId = exerciseId,
                date = System.currentTimeMillis(),
                reps = reps,
                weight = weight
            )
            db.workoutSetDao().insertWorkoutSet(set)
        }
    }

    fun updateMuscleCrossRefs(exerciseId: Long, crossRefs: List<ExerciseMuscleCrossRef>) {
        viewModelScope.launch {
            db.exerciseDao().deleteMuscleCrossRefsForExercise(exerciseId)
            for (ref in crossRefs) {
                db.exerciseDao().insertExerciseMuscleCrossRef(ref)
            }
            _musclesCrossRefs.value = db.exerciseDao().getMusclesForExercise(exerciseId)
        }
    }

    suspend fun deleteExercise() {
        val exId = exercise.value?.id ?: return
        withContext(Dispatchers.IO + NonCancellable) {
            db.workoutSetDao().deleteWorkoutSetsForExercise(exId)
            db.exerciseDao().deleteExerciseCompletely(exId)
        }
    }

    fun deleteWorkoutSet(setId: Long) {
        viewModelScope.launch {
            db.workoutSetDao().deleteWorkoutSetById(setId)
        }
    }

    fun updateExerciseImage(imageUri: String) {
        val ex = _exercise.value ?: return
        viewModelScope.launch {
            val updated = ex.copy(imageResName = imageUri)
            db.exerciseDao().insertExercise(updated)
            _exercise.value = updated
        }
    }
}

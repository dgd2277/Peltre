package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)

    // Map de resourceName de músculo a factor de fatiga (0.0 a 1.0)
    private val _muscleFatigueLevels = MutableStateFlow<Map<String, Float>>(emptyMap())
    val muscleFatigueLevels: StateFlow<Map<String, Float>> = _muscleFatigueLevels

    private var observeJob: Job? = null

    fun loadFatigueData() {
        if (observeJob?.isActive == true) return
        observeJob = viewModelScope.launch {
            combine(
                db.muscleDao().getAllMuscles(),
                db.workoutSetDao().getAllWorkoutSets(),
                db.exerciseDao().getAllExercises()
            ) { muscles, allWorkoutSets, exercises ->
                withContext(Dispatchers.IO) {
                    val crossRefsMap = mutableMapOf<Long, List<com.example.myapplication2.data.ExerciseMuscleCrossRef>>()
                    for (ex in exercises) {
                        crossRefsMap[ex.id] = db.exerciseDao().getMusclesForExercise(ex.id)
                    }

                    val setsByExercise = allWorkoutSets.groupBy { it.exerciseId }
                    val fatigueMap = mutableMapOf<String, Float>()
                    val currentTime = System.currentTimeMillis()

                    for (muscle in muscles) {
                        var totalFatigue = 0f

                        for (exercise in exercises) {
                            val crossRef = crossRefsMap[exercise.id]?.find { it.muscleId == muscle.id }
                            if (crossRef != null && crossRef.percentage > 0) {
                                val setsForExercise = setsByExercise[exercise.id].orEmpty()
                                for (set in setsForExercise) {
                                    val daysPassed = TimeUnit.MILLISECONDS.toDays(currentTime - set.date).coerceAtLeast(0)
                                    val decayFactor = Math.pow(0.85, daysPassed.toDouble()).toFloat()
                                    totalFatigue += set.reps * set.weight * (crossRef.percentage / 100f) * decayFactor
                                }
                            }
                        }

                        val maxExpectedFatigue = muscle.targetVolume
                        val normalizedFatigue = if (maxExpectedFatigue > 0f) {
                            (totalFatigue / maxExpectedFatigue).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        fatigueMap[muscle.imageResName] = normalizedFatigue
                    }

                    fatigueMap
                }
            }.collect { fatigueMap ->
                _muscleFatigueLevels.value = fatigueMap
            }
        }
    }
}


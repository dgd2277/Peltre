package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)

    // Map de resourceName de músculo a factor de fatiga (0.0 a 1.0)
    private val _muscleFatigueLevels = MutableStateFlow<Map<String, Float>>(emptyMap())
    val muscleFatigueLevels: StateFlow<Map<String, Float>> = _muscleFatigueLevels

    fun loadFatigueData() {
        viewModelScope.launch {
            val muscles = db.muscleDao().getAllMuscles().first()
            val allWorkoutSets = db.workoutSetDao().getAllWorkoutSets().first()
            val exercises = db.exerciseDao().getAllExercises().first()
            
            // Precargar todas las referencias en memoria para evitar miles de consultas a la BD
            val crossRefsMap = mutableMapOf<Long, List<com.example.myapplication2.data.ExerciseMuscleCrossRef>>()
            for (ex in exercises) {
                crossRefsMap[ex.id] = db.exerciseDao().getMusclesForExercise(ex.id)
            }
            
            val fatigueMap = mutableMapOf<String, Float>()
            val currentTime = System.currentTimeMillis()

            for (muscle in muscles) {
                var totalFatigue = 0f
                
                for (exercise in exercises) {
                    val crossRefs = crossRefsMap[exercise.id] ?: emptyList()
                    val crossRef = crossRefs.find { it.muscleId == muscle.id }
                    
                    if (crossRef != null && crossRef.percentage > 0) {
                        // El ejercicio afecta a este músculo en 'crossRef.percentage' %
                        val setsForExercise = allWorkoutSets.filter { it.exerciseId == exercise.id }
                        for (set in setsForExercise) {
                            val daysPassed = TimeUnit.MILLISECONDS.toDays(currentTime - set.date).coerceAtLeast(0)
                            val decayFactor = Math.pow(0.85, daysPassed.toDouble()).toFloat()
                            totalFatigue += set.reps * set.weight * (crossRef.percentage / 100f) * decayFactor
                        }
                    }
                }
                // Esto dependerá de los pesos reales del usuario, se puede ajustar.
                val maxExpectedFatigue = muscle.targetVolume 
                val normalizedFatigue = (totalFatigue / maxExpectedFatigue).coerceIn(0f, 1f)
                
                fatigueMap[muscle.imageResName] = normalizedFatigue
            }
            
            _muscleFatigueLevels.value = fatigueMap
        }
    }
}


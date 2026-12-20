package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import com.example.myapplication2.data.Exercise
import com.example.myapplication2.data.Muscle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ProgramViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    
    private val _muscles = MutableStateFlow<List<Muscle>>(emptyList())
    val muscles: StateFlow<List<Muscle>> = _muscles

    fun loadMuscles() {
        viewModelScope.launch {
            db.muscleDao().getAllMuscles().collect { list ->
                _muscles.value = list
            }
        }
    }

    fun updateTargetVolume(muscle: Muscle, newVolume: Float) {
        viewModelScope.launch {
            db.muscleDao().insertMuscle(muscle.copy(targetVolume = newVolume))
        }
    }

    suspend fun getExercisesForMuscle(muscleId: Long): List<Pair<Exercise, Int>> {
        val crossRefs = db.exerciseDao().getMusclesForExercise(muscleId) // wait, this returns muscles for exercise, I need exercises for muscle!
        // Let's get all exercises and filter.
        val exercises = db.exerciseDao().getAllExercises().first()
        val result = mutableListOf<Pair<Exercise, Int>>()
        for (ex in exercises) {
            val refs = db.exerciseDao().getMusclesForExercise(ex.id)
            val ref = refs.find { it.muscleId == muscleId }
            if (ref != null && ref.percentage > 0) {
                result.add(Pair(ex, ref.percentage))
            }
        }
        return result
    }
}

package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import com.example.myapplication2.data.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class SecondActivityViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)

    val exercises: Flow<List<Exercise>> = db.exerciseDao().getAllExercises()

    fun deleteExercise(exerciseId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.workoutSetDao().deleteWorkoutSetsForExercise(exerciseId)
            db.exerciseDao().deleteExerciseCompletely(exerciseId)
        }
    }
}

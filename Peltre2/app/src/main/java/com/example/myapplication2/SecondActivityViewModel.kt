package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.myapplication2.data.AppDatabase
import com.example.myapplication2.data.Exercise
import kotlinx.coroutines.flow.Flow

class SecondActivityViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    
    val exercises: Flow<List<Exercise>> = db.exerciseDao().getAllExercises()
}

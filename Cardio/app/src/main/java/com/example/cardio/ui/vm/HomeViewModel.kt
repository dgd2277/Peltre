package com.example.cardio.ui.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.cardio.data.AppDatabase
import com.example.cardio.data.WorkoutRepository

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = WorkoutRepository(AppDatabase.get(app))
    val workouts = repo.workouts
}



package com.example.myapplication2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication2.data.AppDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class GeneralHistoryItem {
    data class Header(val dateString: String) : GeneralHistoryItem()
    data class SetItem(val setId: Long, val exerciseName: String, val reps: Int, val weight: Float) : GeneralHistoryItem()
}

class GeneralHistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    
    private val _historyItems = MutableStateFlow<List<GeneralHistoryItem>>(emptyList())
    val historyItems: StateFlow<List<GeneralHistoryItem>> = _historyItems

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    fun loadHistory() {
        viewModelScope.launch {
            db.workoutSetDao().getAllWorkoutSets().collect { allSets ->
                val exercises = db.exerciseDao().getAllExercises().first().associateBy { it.id }

                val grouped = allSets.groupBy { dateFormat.format(Date(it.date)) }
                
                val newHistoryList = mutableListOf<GeneralHistoryItem>()
                for ((dateStr, daySets) in grouped) {
                    newHistoryList.add(GeneralHistoryItem.Header(dateStr))
                    for (set in daySets) {
                        val exName = exercises[set.exerciseId]?.name ?: "Desconocido"
                        newHistoryList.add(GeneralHistoryItem.SetItem(set.id, exName, set.reps, set.weight))
                    }
                }
                _historyItems.value = newHistoryList
            }
        }
    }

    fun deleteWorkoutSet(setId: Long) {
        viewModelScope.launch {
            db.workoutSetDao().deleteWorkoutSetById(setId)
        }
    }
}

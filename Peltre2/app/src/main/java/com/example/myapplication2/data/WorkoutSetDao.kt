package com.example.myapplication2.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSetDao {
    @Insert
    suspend fun insertWorkoutSet(workoutSet: WorkoutSet)

    @Query("SELECT * FROM workout_sets ORDER BY date DESC")
    fun getAllWorkoutSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY date DESC")
    fun getWorkoutSetsForExercise(exerciseId: Long): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets WHERE date >= :sinceDate ORDER BY date DESC")
    suspend fun getRecentWorkoutSets(sinceDate: Long): List<WorkoutSet>

    @Query("DELETE FROM workout_sets WHERE exerciseId = :exerciseId")
    suspend fun deleteWorkoutSetsForExercise(exerciseId: Long)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteWorkoutSetById(id: Long)
}

package com.example.cardio.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY dateUtc DESC")
    fun getAll(): Flow<List<Workout>>

    @Insert suspend fun insert(workout: Workout): Long
    @Delete suspend fun delete(workout: Workout)
    @Query("SELECT * FROM workouts WHERE id = :id") fun getById(id: Long): Flow<Workout>
}

@Dao
interface WorkoutPointDao {
    @Query("SELECT * FROM workout_points WHERE workoutId = :workoutId ORDER BY tMs ASC")
    fun pointsFor(workoutId: Long): Flow<List<WorkoutPoint>>

    @Insert suspend fun insertAll(points: List<WorkoutPoint>)
}

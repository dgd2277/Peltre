package com.example.myapplication2.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MuscleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMuscle(muscle: Muscle): Long

    @Query("SELECT * FROM muscles")
    fun getAllMuscles(): Flow<List<Muscle>>

    @Query("SELECT * FROM muscles WHERE id = :id")
    suspend fun getMuscleById(id: Long): Muscle?
}

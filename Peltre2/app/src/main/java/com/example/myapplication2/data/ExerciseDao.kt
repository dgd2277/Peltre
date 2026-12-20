package com.example.myapplication2.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: Exercise): Long

    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getExerciseCount(): Int

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): Exercise?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseMuscleCrossRef(crossRef: ExerciseMuscleCrossRef)

    @Query("DELETE FROM exercise_muscle_cross_ref WHERE exerciseId = :exerciseId")
    suspend fun deleteMuscleCrossRefsForExercise(exerciseId: Long)

    @Query("SELECT * FROM exercise_muscle_cross_ref WHERE exerciseId = :exerciseId")
    suspend fun getMusclesForExercise(exerciseId: Long): List<ExerciseMuscleCrossRef>

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteExerciseById(id: Long)

    @Transaction
    suspend fun deleteExerciseCompletely(exerciseId: Long) {
        deleteMuscleCrossRefsForExercise(exerciseId)
        deleteExerciseById(exerciseId)
    }
}

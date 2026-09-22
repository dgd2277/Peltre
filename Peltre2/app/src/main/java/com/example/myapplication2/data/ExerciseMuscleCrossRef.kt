package com.example.myapplication2.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "exercise_muscle_cross_ref",
    primaryKeys = ["exerciseId", "muscleId"],
    foreignKeys = [
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Muscle::class, parentColumns = ["id"], childColumns = ["muscleId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("muscleId")]
)
data class ExerciseMuscleCrossRef(
    val exerciseId: Long,
    val muscleId: Long,
    val percentage: Int // 0 to 100
)

package com.example.cardio.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.util.*

enum class WorkoutType { RUN, BIKE }

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: WorkoutType,
    val startedAtEpochMs: Long,
    val distanceM: Double,
    val durationMs: Long,
    val avgKmh: Double
)

@Entity(
    tableName = "workout_points",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class WorkoutPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val tMs: Long,                 // ms desde inicio
    val lat: Double,
    val lon: Double,
    val altM: Double?,
    val distFromStartM: Double,    // distancia acumulada
    val speedKmh: Double           // velocidad suavizada instante
)

class Converters {
    @TypeConverter fun fromType(t: WorkoutType) = t.name
    @TypeConverter fun toType(s: String) = WorkoutType.valueOf(s)
}

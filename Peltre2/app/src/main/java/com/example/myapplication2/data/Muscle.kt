package com.example.myapplication2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "muscles")
data class Muscle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val imageResName: String, // e.g., "pectoral", "quadriceps"
    val targetVolume: Float = 5000f
)

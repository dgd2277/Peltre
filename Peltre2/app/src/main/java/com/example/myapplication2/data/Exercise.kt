package com.example.myapplication2.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val imageResName: String // e.g., "pressbanca", "sentadilla"
)

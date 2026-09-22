package com.example.cardio.data

import android.content.Context
import androidx.room.*

@Database(
    entities = [Workout::class, WorkoutPoint::class],
    version = 1, exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun pointDao(): WorkoutPointDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "cardio.db").build()
                    .also { INSTANCE = it }
            }
    }
}

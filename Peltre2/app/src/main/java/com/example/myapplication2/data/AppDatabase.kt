package com.example.myapplication2.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Muscle::class, Exercise::class, ExerciseMuscleCrossRef::class, WorkoutSet::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun muscleDao(): MuscleDao
    abstract fun workoutSetDao(): WorkoutSetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "peltre2_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedDatabase()
            }

            override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                super.onDestructiveMigration(db)
                seedDatabase()
            }
            
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                seedDatabase()
            }
            
            private fun seedDatabase() {
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        val exerciseDao = database.exerciseDao()
                        // Ensure we only seed if empty
                        if (exerciseDao.getExerciseCount() == 0) {
                            populateDatabase(database)
                        }
                    }
                }
            }

            suspend fun populateDatabase(db: AppDatabase) {
                val exerciseDao = db.exerciseDao()
                val muscleDao = db.muscleDao()

                // Insertar 92 musculos extraidos con IDs fijos para evitar duplicados
                for (i in 1..92) {
                    muscleDao.insertMuscle(Muscle(id = i.toLong(), name = "Músculo $i", imageResName = "muscle_$i"))
                }

                // Insertar ejercicios base con IDs fijos para evitar duplicados en concurrencia
                val exercises = listOf(
                    Exercise(id = 1, name = "Press Banca", imageResName = "pressbanca"),
                    Exercise(id = 2, name = "Sentadillas", imageResName = "sentadilla"),
                    Exercise(id = 3, name = "Ext Quadriceps", imageResName = "extquad"),
                    Exercise(id = 4, name = "Peso Muerto", imageResName = "pesomuerto"),
                    Exercise(id = 5, name = "Curl Femoral", imageResName = "curlfemoral"),
                    Exercise(id = 6, name = "Abducción", imageResName = "abduccion"),
                    Exercise(id = 7, name = "Dominada Supina", imageResName = "dominadasupina"),
                    Exercise(id = 8, name = "Dominada Prona", imageResName = "dominadaprona"),
                    Exercise(id = 9, name = "Curl Reverso", imageResName = "curlreverso"),
                    Exercise(id = 10, name = "Curl", imageResName = "curl"),
                    Exercise(id = 11, name = "Extensión Triceps", imageResName = "exttriceps"),
                    Exercise(id = 12, name = "Fondos", imageResName = "fondos"),
                    Exercise(id = 13, name = "Flexiones", imageResName = "flexiones"),
                    Exercise(id = 14, name = "Hip Thrust", imageResName = "hipthrust"),
                    Exercise(id = 15, name = "Patada", imageResName = "patadagluteo"),
                    Exercise(id = 16, name = "Oblicuos", imageResName = "oblicuos"),
                    Exercise(id = 17, name = "Aduccion", imageResName = "aduccion"),
                    Exercise(id = 18, name = "Abdominal", imageResName = "abdominal"),
                    Exercise(id = 19, name = "Prensa Horizontal", imageResName = "prensahorizontal"),
                    Exercise(id = 20, name = "Prensa Inclinado", imageResName = "prensainclinado"),
                    Exercise(id = 21, name = "Press Militar", imageResName = "prensamilitar"),
                    Exercise(id = 22, name = "Remo Polea", imageResName = "remopolea"),
                    Exercise(id = 23, name = "Tiro Vertical", imageResName = "tirovertical")
                )

                for (ex in exercises) {
                    exerciseDao.insertExercise(ex)
                }
            }
        }
    }
}

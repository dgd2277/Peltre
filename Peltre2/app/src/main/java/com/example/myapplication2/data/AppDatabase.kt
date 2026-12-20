package com.example.myapplication2.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(entities = [Muscle::class, Exercise::class, ExerciseMuscleCrossRef::class, WorkoutSet::class], version = 12, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun muscleDao(): MuscleDao
    abstract fun workoutSetDao(): WorkoutSetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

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
                        seedMutex.withLock {
                            val exerciseDao = database.exerciseDao()
                            // Ensure we only seed if empty
                            if (exerciseDao.getExerciseCount() == 0) {
                                populateDatabase(database)
                            }
                        }
                    }
                }
            }

            suspend fun populateDatabase(db: AppDatabase) {
                val exerciseDao = db.exerciseDao()
                val muscleDao = db.muscleDao()

                // Insertar los 45 musculos editables con volumen objetivo calibrado por grupo muscular (hipertrofia MAV + factor de carga)
                val muscles = listOf(
                    Muscle(id = 1L, name = "Abdominales", imageResName = "abdominales", targetVolume = 4500f),
                    Muscle(id = 2L, name = "Aductor", imageResName = "aductor", targetVolume = 5500f),
                    Muscle(id = 3L, name = "Ancóneo", imageResName = "anconeo", targetVolume = 2200f),
                    Muscle(id = 4L, name = "Bíceps", imageResName = "biceps_img", targetVolume = 4500f),
                    Muscle(id = 5L, name = "Bíceps Femoral", imageResName = "biceps_femoral", targetVolume = 6500f),
                    Muscle(id = 6L, name = "Braquiorradial", imageResName = "braquioradial", targetVolume = 4000f),
                    Muscle(id = 7L, name = "Cuádriceps", imageResName = "cuadriceps", targetVolume = 9500f),
                    Muscle(id = 8L, name = "Deltoide Anterior", imageResName = "deltoide_anterior", targetVolume = 5500f),
                    Muscle(id = 9L, name = "Deltoide Medio", imageResName = "deltoide_medio", targetVolume = 3500f),
                    Muscle(id = 10L, name = "Deltoides Posterior", imageResName = "deltoides_posterior", targetVolume = 4500f),
                    Muscle(id = 11L, name = "Dorsal", imageResName = "dorsal", targetVolume = 8000f),
                    Muscle(id = 12L, name = "Dorso", imageResName = "dorso", targetVolume = 2200f),
                    Muscle(id = 13L, name = "Escaleno", imageResName = "escaleno", targetVolume = 1500f),
                    Muscle(id = 14L, name = "Esternocleidomastoideo", imageResName = "esternocleidomastoideo", targetVolume = 1500f),
                    Muscle(id = 15L, name = "Extensor Dedos", imageResName = "extensor_dedos", targetVolume = 2000f),
                    Muscle(id = 16L, name = "Extensor Dedos Pie", imageResName = "extensor_dedos_pie", targetVolume = 2000f),
                    Muscle(id = 17L, name = "Fascia Lata", imageResName = "fascia_lata", targetVolume = 2500f),
                    Muscle(id = 18L, name = "Flexores Dedos", imageResName = "flexores_dedos", targetVolume = 4000f),
                    Muscle(id = 19L, name = "Gemelo Externo", imageResName = "gemelo_externo", targetVolume = 3500f),
                    Muscle(id = 20L, name = "Gemelo Interno", imageResName = "gemelo_interno", targetVolume = 3500f),
                    Muscle(id = 21L, name = "Glúteo Mayor", imageResName = "gluteo_mayor", targetVolume = 9000f),
                    Muscle(id = 22L, name = "Glúteo Medio", imageResName = "gluteo_medio", targetVolume = 4500f),
                    Muscle(id = 23L, name = "Glúteo Menor", imageResName = "gluteo_menor", targetVolume = 3500f),
                    Muscle(id = 24L, name = "Ilíaco", imageResName = "iliaco", targetVolume = 2000f),
                    Muscle(id = 25L, name = "Infraespinoso", imageResName = "infraespinoso", targetVolume = 3500f),
                    Muscle(id = 26L, name = "Mano", imageResName = "mano", targetVolume = 4000f),
                    Muscle(id = 27L, name = "Oblicuo Inferior", imageResName = "oblicuos_inferior", targetVolume = 3800f),
                    Muscle(id = 28L, name = "Oblicuo Superior", imageResName = "oblicuo_sup", targetVolume = 3800f),
                    Muscle(id = 29L, name = "Pectíneo", imageResName = "pectineo", targetVolume = 3000f),
                    Muscle(id = 30L, name = "Pectoral", imageResName = "pectoral", targetVolume = 6500f),
                    Muscle(id = 31L, name = "Pectoral Superior", imageResName = "pectoral_suprior", targetVolume = 5000f),
                    Muscle(id = 32L, name = "Peroneo", imageResName = "peroneo", targetVolume = 2000f),
                    Muscle(id = 33L, name = "Psoas", imageResName = "psoas", targetVolume = 2000f),
                    Muscle(id = 34L, name = "Romboide", imageResName = "romboide", targetVolume = 6000f),
                    Muscle(id = 35L, name = "Sartorio", imageResName = "sartorio", targetVolume = 1800f),
                    Muscle(id = 36L, name = "Semimembranoso", imageResName = "semimembranoso", targetVolume = 6500f),
                    Muscle(id = 37L, name = "Serrato", imageResName = "serrato", targetVolume = 3000f),
                    Muscle(id = 38L, name = "Sóleo", imageResName = "soleo", targetVolume = 3500f),
                    Muscle(id = 39L, name = "Supinador", imageResName = "supinador", targetVolume = 2500f),
                    Muscle(id = 40L, name = "Tibial", imageResName = "tibial", targetVolume = 2000f),
                    Muscle(id = 41L, name = "Trapecio", imageResName = "trapecio", targetVolume = 6500f),
                    Muscle(id = 42L, name = "Tríceps Largo", imageResName = "triceps_largo", targetVolume = 4500f),
                    Muscle(id = 43L, name = "Tríceps Lateral", imageResName = "triceps_lateral", targetVolume = 4500f),
                    Muscle(id = 44L, name = "Tríceps Medial", imageResName = "triceps_medial", targetVolume = 4500f),
                    Muscle(id = 45L, name = "Vasto Externo", imageResName = "vasto_externo", targetVolume = 9000f)
                )
                for (m in muscles) {
                    muscleDao.insertMuscle(m)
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

                // Activación muscular por defecto basada en datos biomecánicos y EMG (% MVIC orientativo)
                val defaultActivations = listOf(
                    // 1: Press Banca
                    Triple(1L, 30L, 90), Triple(1L, 31L, 65), Triple(1L, 8L, 75),
                    Triple(1L, 43L, 65), Triple(1L, 44L, 65), Triple(1L, 42L, 55),
                    Triple(1L, 37L, 30), Triple(1L, 3L, 30),
                    // 2: Sentadillas
                    Triple(2L, 7L, 85), Triple(2L, 45L, 85), Triple(2L, 21L, 75),
                    Triple(2L, 2L, 60), Triple(2L, 5L, 30), Triple(2L, 36L, 30),
                    Triple(2L, 1L, 45), Triple(2L, 28L, 35), Triple(2L, 27L, 35),
                    Triple(2L, 22L, 30), Triple(2L, 19L, 25), Triple(2L, 20L, 25), Triple(2L, 38L, 30),
                    // 3: Ext Quadriceps
                    Triple(3L, 7L, 95), Triple(3L, 45L, 90),
                    // 4: Peso Muerto
                    Triple(4L, 21L, 85), Triple(4L, 5L, 75), Triple(4L, 36L, 75),
                    Triple(4L, 41L, 65), Triple(4L, 11L, 50), Triple(4L, 34L, 45),
                    Triple(4L, 7L, 55), Triple(4L, 45L, 50), Triple(4L, 2L, 50),
                    Triple(4L, 1L, 55), Triple(4L, 28L, 45), Triple(4L, 27L, 45),
                    Triple(4L, 26L, 50), Triple(4L, 18L, 50), Triple(4L, 6L, 35),
                    // 5: Curl Femoral
                    Triple(5L, 5L, 90), Triple(5L, 36L, 85), Triple(5L, 19L, 35),
                    Triple(5L, 20L, 35), Triple(5L, 35L, 20),
                    // 6: Abducción
                    Triple(6L, 22L, 85), Triple(6L, 23L, 80), Triple(6L, 17L, 65), Triple(6L, 21L, 45),
                    // 7: Dominada Supina
                    Triple(7L, 11L, 90), Triple(7L, 4L, 80), Triple(7L, 6L, 60),
                    Triple(7L, 39L, 50), Triple(7L, 34L, 65), Triple(7L, 41L, 55),
                    Triple(7L, 10L, 50), Triple(7L, 25L, 40), Triple(7L, 1L, 45),
                    Triple(7L, 26L, 55), Triple(7L, 18L, 55), Triple(7L, 30L, 25),
                    // 8: Dominada Prona
                    Triple(8L, 11L, 95), Triple(8L, 34L, 70), Triple(8L, 41L, 65),
                    Triple(8L, 25L, 50), Triple(8L, 10L, 55), Triple(8L, 6L, 65),
                    Triple(8L, 4L, 55), Triple(8L, 1L, 45), Triple(8L, 26L, 60), Triple(8L, 18L, 60),
                    // 9: Curl Reverso
                    Triple(9L, 6L, 85), Triple(9L, 12L, 75), Triple(9L, 15L, 65),
                    Triple(9L, 4L, 60), Triple(9L, 3L, 25),
                    // 10: Curl
                    Triple(10L, 4L, 95), Triple(10L, 6L, 65), Triple(10L, 39L, 50),
                    Triple(10L, 26L, 40), Triple(10L, 18L, 40), Triple(10L, 8L, 20),
                    // 11: Extensión Triceps
                    Triple(11L, 42L, 90), Triple(11L, 43L, 80), Triple(11L, 44L, 80), Triple(11L, 3L, 45),
                    // 12: Fondos
                    Triple(12L, 30L, 85), Triple(12L, 43L, 85), Triple(12L, 44L, 85),
                    Triple(12L, 42L, 75), Triple(12L, 8L, 70), Triple(12L, 31L, 45),
                    Triple(12L, 37L, 35), Triple(12L, 3L, 35), Triple(12L, 1L, 25),
                    // 13: Flexiones
                    Triple(13L, 30L, 90), Triple(13L, 31L, 65), Triple(13L, 8L, 70),
                    Triple(13L, 43L, 75), Triple(13L, 44L, 75), Triple(13L, 42L, 65),
                    Triple(13L, 37L, 70), Triple(13L, 1L, 50), Triple(13L, 28L, 40),
                    Triple(13L, 27L, 40), Triple(13L, 3L, 30),
                    // 14: Hip Thrust
                    Triple(14L, 21L, 95), Triple(14L, 22L, 55), Triple(14L, 5L, 45),
                    Triple(14L, 36L, 45), Triple(14L, 2L, 40), Triple(14L, 7L, 30), Triple(14L, 45L, 30),
                    // 15: Patada
                    Triple(15L, 21L, 90), Triple(15L, 22L, 50), Triple(15L, 23L, 45),
                    Triple(15L, 5L, 50), Triple(15L, 36L, 45),
                    // 16: Oblicuos
                    Triple(16L, 28L, 90), Triple(16L, 27L, 90), Triple(16L, 1L, 50),
                    Triple(16L, 33L, 30), Triple(16L, 24L, 25),
                    // 17: Aduccion
                    Triple(17L, 2L, 95), Triple(17L, 29L, 80), Triple(17L, 35L, 25),
                    // 18: Abdominal
                    Triple(18L, 1L, 85), Triple(18L, 28L, 45), Triple(18L, 27L, 50),
                    Triple(18L, 33L, 30), Triple(18L, 24L, 30), Triple(18L, 14L, 25),
                    // 19: Prensa Horizontal
                    Triple(19L, 7L, 80), Triple(19L, 45L, 80), Triple(19L, 21L, 45),
                    Triple(19L, 2L, 40), Triple(19L, 5L, 25), Triple(19L, 36L, 25),
                    Triple(19L, 38L, 25), Triple(19L, 19L, 20), Triple(19L, 20L, 20),
                    // 20: Prensa Inclinado (Press Inclinado)
                    Triple(20L, 31L, 90), Triple(20L, 30L, 70), Triple(20L, 8L, 80),
                    Triple(20L, 43L, 65), Triple(20L, 44L, 65), Triple(20L, 42L, 55),
                    Triple(20L, 37L, 35), Triple(20L, 3L, 30),
                    // 21: Press Militar
                    Triple(21L, 8L, 90), Triple(21L, 9L, 65), Triple(21L, 31L, 50),
                    Triple(21L, 41L, 60), Triple(21L, 42L, 70), Triple(21L, 43L, 70),
                    Triple(21L, 44L, 70), Triple(21L, 37L, 50), Triple(21L, 1L, 45),
                    Triple(21L, 28L, 35), Triple(21L, 27L, 35), Triple(21L, 3L, 30),
                    // 22: Remo Polea
                    Triple(22L, 11L, 85), Triple(22L, 34L, 85), Triple(22L, 41L, 80),
                    Triple(22L, 10L, 70), Triple(22L, 25L, 50), Triple(22L, 4L, 55),
                    Triple(22L, 6L, 50), Triple(22L, 26L, 50), Triple(22L, 18L, 50),
                    // 23: Tiro Vertical
                    Triple(23L, 11L, 90), Triple(23L, 34L, 65), Triple(23L, 41L, 55),
                    Triple(23L, 10L, 50), Triple(23L, 25L, 45), Triple(23L, 4L, 55),
                    Triple(23L, 6L, 55), Triple(23L, 26L, 50), Triple(23L, 18L, 50),
                    Triple(23L, 30L, 25)
                )

                for ((exId, muscleId, pct) in defaultActivations) {
                    exerciseDao.insertExerciseMuscleCrossRef(
                        ExerciseMuscleCrossRef(exerciseId = exId, muscleId = muscleId, percentage = pct)
                    )
                }
            }
        }
    }
}

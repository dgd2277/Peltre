package com.example.cardio.data

class WorkoutRepository(private val db: AppDatabase) {
    val workouts = db.workoutDao().getAll()
    fun workout(id: Long) = db.workoutDao().getById(id)
    fun pointsFor(id: Long) = db.pointDao().pointsFor(id)

    suspend fun saveWorkout(
        header: Workout,
        points: List<WorkoutPoint>
    ): Long {
        val id = db.workoutDao().insert(header)
        if (points.isNotEmpty()) {
            db.pointDao().insertAll(points.map { it.copy(workoutId = id) })
        }
        return id
    }
}



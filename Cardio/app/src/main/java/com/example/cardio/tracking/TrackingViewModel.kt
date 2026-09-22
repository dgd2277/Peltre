package com.example.cardio.tracking

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cardio.data.AppDatabase
import com.example.cardio.data.Workout
import com.example.cardio.data.WorkoutRepository
import com.example.cardio.data.WorkoutType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TrackingUiState(
    val isTracking: Boolean = false,
    val elapsedMs: Long = 0L,
    val distanceM: Double = 0.0,
    val avgKmh: Double = 0.0,
    val error: String? = null
) {
    val paceKmhStr: String get() = String.format("%.1f", avgKmh)
    val distanceKmStr: String get() = String.format("%.2f", distanceM / 1000.0)
    val timeStr: String get() {
        val total = elapsedMs / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }
}

class TrackingViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = WorkoutRepository(AppDatabase.get(app))

    val ui: StateFlow<TrackingUiState> = TrackingBus.snapshot
        .map { snap ->
            TrackingUiState(
                isTracking = snap.isTracking,
                elapsedMs = snap.elapsedMs,
                distanceM = snap.distanceM,
                avgKmh = snap.avgKmh,
                error = snap.error
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackingUiState())

    fun pause() = send(TrackingService.ACTION_PAUSE)
    fun resume() = send(TrackingService.ACTION_RESUME)

    /**
     * Finaliza y guarda EXACTAMENTE lo que marcaba el Service/notificación.
     */
    suspend fun finish(type: WorkoutType): Long {
        val snap = TrackingBus.snapshot.value

        // Guardar primero (antes de STOP, porque STOP limpia)
        val workout = Workout(
            type = type,
            dateUtc = System.currentTimeMillis(),
            durationMs = snap.elapsedMs,
            distanceM = snap.distanceM,
            avgSpeedKmh = snap.avgKmh
        )
        val id = repo.saveWorkout(workout, emptyList())

        // Parar servicio después
        send(TrackingService.ACTION_STOP)

        return id
    }

    fun onClearedFromUI() {
        // No paramos nada aquí: la fuente de verdad es el Service.
        // Solo se para al pulsar "Finalizar" (finish()) o si tú lo decides.
    }

    private fun send(action: String) {
        val ctx = getApplication<Application>()
        val i = Intent(ctx, TrackingService::class.java).apply { this.action = action }
        ctx.startService(i)
    }
}

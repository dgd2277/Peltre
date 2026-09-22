package com.example.cardio.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TrackingSnapshot(
    val sessionId: Long = 0L,
    val startUtcMs: Long = 0L,
    val isTracking: Boolean = false,
    val distanceM: Double = 0.0,
    val elapsedMs: Long = 0L,
    val avgKmh: Double = 0.0,
    val error: String? = null
)

object TrackingBus {
    private val _snapshot = MutableStateFlow(TrackingSnapshot())
    val snapshot: StateFlow<TrackingSnapshot> = _snapshot.asStateFlow()

    fun update(s: TrackingSnapshot) {
        _snapshot.value = s
    }
}

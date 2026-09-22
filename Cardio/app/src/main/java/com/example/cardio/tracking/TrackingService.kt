package com.example.cardio.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.cardio.R
import com.google.android.gms.location.*
import android.os.Handler
import android.os.Looper

class TrackingService : Service() {

    companion object {
        private const val TAG = "TrackingService"

        private const val CHANNEL_ID = "tracking_channel"
        private const val CHANNEL_NAME = "Tracking"
        private const val NOTIF_ID = 1001

        // Acciones públicas
        const val ACTION_START = "com.example.cardio.TRACK_START"   // NUEVO entreno (reset)
        const val ACTION_STOP = "com.example.cardio.TRACK_STOP"     // Finalizar (limpia)
        const val ACTION_PAUSE = "com.example.cardio.TRACK_PAUSE"
        const val ACTION_RESUME = "com.example.cardio.TRACK_RESUME"

        private const val PREFS = "tracking_state"

        // Ajustes de localización
        private const val UPDATE_INTERVAL_MS = 2000L
        private const val MIN_UPDATE_INTERVAL_MS = 1000L
        private const val MIN_DISTANCE_M = 0f

        private const val MAX_ACC_METERS = 25f
        private const val MIN_STEP_METERS = 1.0
    }

    private lateinit var fused: FusedLocationProviderClient
    private lateinit var callback: LocationCallback

    private var lastLoc: Location? = null
    private var totalDistanceM: Double = 0.0

    // Tiempo con pausa: elapsed = accumulated + (now - base) si está corriendo
    private var accumulatedMs: Long = 0L
    private var baseElapsedRealtime: Long = 0L

    private var isTracking: Boolean = false

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onNewLocation(loc)
            }
        }

        restoreSnapshotIfAny()
        publishSnapshot(error = null)
        Log.i(TAG, "onCreate restored dist=${"%.1f".format(totalDistanceM)}m elapsed=${currentElapsedMs()}ms")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startNewWorkout()     // <-- CLAVE: NUEVO entreno (reset)
            ACTION_RESUME -> resumeTracking()
            ACTION_PAUSE -> pauseTracking()
            ACTION_STOP -> stopTracking()
            null -> Log.w(TAG, "onStartCommand null intent")
            else -> Log.w(TAG, "onStartCommand action=${intent.action}")
        }
        return START_STICKY
    }

    // ---------------------------
    // Flujo correcto por acción
    // ---------------------------

    private fun startNewWorkout() {
        Log.i(TAG, "startNewWorkout (RESET)")

        // 1) Reset completo (memoria + prefs)
        resetStateInMemory()
        clearSnapshotPrefs()
        publishSnapshot(error = null)

        // 2) Arranca desde cero
        accumulatedMs = 0L
        baseElapsedRealtime = SystemClock.elapsedRealtime()
        isTracking = false

        // 3) Reanuda (arranque real)
        resumeTracking()
    }
    private val handler = Handler(Looper.getMainLooper())
    private val tickRunnable = object : Runnable {
        override fun run() {
            if (isTracking) {
                publishSnapshot(error = null)
                updateNotification("Tracking en curso")
                handler.postDelayed(this, 1000L)
            }
        }
    }

    private fun startTicker() {
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    private fun stopTicker() {
        handler.removeCallbacks(tickRunnable)
    }

    private fun resumeTracking() {
        // 1) Ubicación activada
        if (!LocationUtils.isLocationEnabled(this)) {
            val msg = "Ubicación desactivada. Actívala para continuar."
            Log.w(TAG, msg)
            isTracking = false
            publishSnapshot(error = msg)
            updateNotification(status = "Ubicación desactivada")
            persistSnapshot()
            return
        }

        // 2) Permisos
        if (!LocationUtils.hasLocationPermission(this)) {
            val msg = "Faltan permisos de ubicación (FINE/COARSE)."
            Log.w(TAG, msg)
            isTracking = false
            publishSnapshot(error = msg)
            updateNotification(status = "Sin permisos de ubicación")
            persistSnapshot()
            return
        }

        // 3) Base de tiempo
        if (baseElapsedRealtime == 0L) baseElapsedRealtime = SystemClock.elapsedRealtime()

        ensureChannel()

        val elapsedMs = currentElapsedMs()
        startForegroundCompat(
            buildNotification(
                status = "Tracking activo",
                distanceM = totalDistanceM,
                elapsedMs = elapsedMs,
                avgKmh = computeAvgKmh(totalDistanceM, elapsedMs)
            )
        )

        requestLocationUpdatesSafely()

        isTracking = true
        publishSnapshot(error = null)
        persistSnapshot()

        Log.i(TAG, "resumeTracking OK")
    }

    private fun pauseTracking() {
        if (!isTracking) return
        Log.i(TAG, "pauseTracking")

        // congela tiempo
        accumulatedMs = currentElapsedMs()
        baseElapsedRealtime = 0L

        try {
            fused.removeLocationUpdates(callback)
        } catch (e: Exception) {
            Log.w(TAG, "removeLocationUpdates failed: ${e.message}", e)
        }

        isTracking = false
        publishSnapshot(error = null)
        persistSnapshot()

        updateNotification(status = "Pausado")
    }

    private fun stopTracking() {
        Log.i(TAG, "stopTracking")

        // congela tiempo final
        accumulatedMs = currentElapsedMs()
        baseElapsedRealtime = 0L

        try {
            fused.removeLocationUpdates(callback)
        } catch (e: Exception) {
            Log.w(TAG, "removeLocationUpdates failed: ${e.message}", e)
        }

        isTracking = false
        publishSnapshot(error = null)
        persistSnapshot()

        stopForegroundCompat()

        // IMPORTANTÍSIMO: limpiar para que el siguiente ejercicio empiece en 0
        resetStateInMemory()
        clearSnapshotPrefs()
        publishSnapshot(error = null)

        // cancela notificación
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)

        stopSelf()
    }

    // ---------------------------
    // Location updates
    // ---------------------------

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdatesSafely() {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_DISTANCE_M)
            .setWaitForAccurateLocation(true)
            .build()

        try {
            fused.requestLocationUpdates(req, callback, mainLooper)
            Log.i(TAG, "requestLocationUpdates OK")
        } catch (se: SecurityException) {
            // Permiso revocado en caliente
            val msg = "Permiso de ubicación revocado."
            Log.w(TAG, msg, se)
            isTracking = false
            publishSnapshot(error = msg)
            updateNotification(status = "Sin permisos de ubicación")
            persistSnapshot()
        }
    }

    private fun onNewLocation(loc: Location) {
        if (!isTracking) return

        // filtro precisión
        if (!loc.hasAccuracy() || loc.accuracy.isNaN() || loc.accuracy > MAX_ACC_METERS) return

        val prev = lastLoc
        if (prev != null) {
            val d = prev.distanceTo(loc).toDouble()
            if (d >= MIN_STEP_METERS) totalDistanceM += d
        }
        lastLoc = loc

        val elapsedMs = currentElapsedMs()
        val avgKmh = computeAvgKmh(totalDistanceM, elapsedMs)

        // log concluyente pantalla on/off
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        Log.i(TAG, "LOC lat=${loc.latitude} lon=${loc.longitude} acc=${loc.accuracy} interactive=${pm.isInteractive}")
        Log.i(TAG, "STATS dist=${"%.1f".format(totalDistanceM)}m elapsed=${elapsedMs}ms avg=${"%.2f".format(avgKmh)}km/h")

        publishSnapshot(error = null)
        persistSnapshot()
        updateNotification(status = "Tracking en curso")
    }

    private fun currentElapsedMs(): Long {
        return if (baseElapsedRealtime > 0L) {
            accumulatedMs + (SystemClock.elapsedRealtime() - baseElapsedRealtime)
        } else {
            accumulatedMs
        }
    }

    private fun computeAvgKmh(distanceM: Double, elapsedMs: Long): Double {
        if (elapsedMs <= 0) return 0.0
        val mps = distanceM / (elapsedMs / 1000.0)
        return mps * 3.6
    }

    // ---------------------------
    // Notificación
    // ---------------------------

    private fun updateNotification(status: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val elapsedMs = currentElapsedMs()
        val notif = buildNotification(
            status = status,
            distanceM = totalDistanceM,
            elapsedMs = elapsedMs,
            avgKmh = computeAvgKmh(totalDistanceM, elapsedMs)
        )
        nm.notify(NOTIF_ID, notif)
    }

    private fun buildNotification(
        status: String,
        distanceM: Double,
        elapsedMs: Long,
        avgKmh: Double
    ): Notification {
        val km = distanceM / 1000.0
        val timeStr = formatElapsed(elapsedMs)

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pi = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(status)
            .setContentText("Dist ${"%.2f".format(km)} km · ${"%.1f".format(avgKmh)} km/h · $timeStr")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()
    }

    private fun formatElapsed(ms: Long): String {
        val totalSec = (ms / 1000).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return

        val ch = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(ch)
    }

    // ---------------------------
    // Bus (UI)
    // ---------------------------

    private fun publishSnapshot(error: String?) {
        val elapsedMs = currentElapsedMs()
        TrackingBus.update(
            TrackingSnapshot(
                isTracking = isTracking,
                distanceM = totalDistanceM,
                elapsedMs = elapsedMs,
                avgKmh = computeAvgKmh(totalDistanceM, elapsedMs),
                error = error
            )
        )
    }

    // ---------------------------
    // Persistencia mínima
    // ---------------------------

    private fun persistSnapshot() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        prefs.edit()
            .putBoolean("isTracking", isTracking)
            .putLong("accumulatedMs", accumulatedMs)
            .putLong("baseElapsed", baseElapsedRealtime)
            .putFloat("distanceM", totalDistanceM.toFloat())
            .putString("lastLat", lastLoc?.latitude?.toString())
            .putString("lastLon", lastLoc?.longitude?.toString())
            .apply()
    }

    private fun restoreSnapshotIfAny() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        isTracking = prefs.getBoolean("isTracking", false)
        accumulatedMs = prefs.getLong("accumulatedMs", 0L)
        baseElapsedRealtime = prefs.getLong("baseElapsed", 0L)
        totalDistanceM = prefs.getFloat("distanceM", 0f).toDouble()

        val latStr = prefs.getString("lastLat", null)
        val lonStr = prefs.getString("lastLon", null)
        if (latStr != null && lonStr != null) {
            val l = Location("restored")
            l.latitude = latStr.toDoubleOrNull() ?: 0.0
            l.longitude = lonStr.toDoubleOrNull() ?: 0.0
            lastLoc = l
        }
    }

    private fun clearSnapshotPrefs() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().clear().apply()
    }

    private fun resetStateInMemory() {
        lastLoc = null
        totalDistanceM = 0.0
        accumulatedMs = 0L
        baseElapsedRealtime = 0L
        isTracking = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

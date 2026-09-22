package com.example.cardio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.cardio.nav.Routes
import com.example.cardio.tracking.TrackingService
import com.example.cardio.ui.HomeScreen
import com.example.cardio.ui.SessionScreen
import com.example.cardio.ui.theme.AppTheme

class MainActivity : ComponentActivity() {

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* el usuario reintenta pulsando */ }

    private val locLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* el usuario reintenta pulsando */ }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun hasNotifPermission(): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    private fun startTrackingServiceNewWorkout() {
        val i = Intent(this, TrackingService::class.java).apply {
            action = TrackingService.ACTION_START // NUEVO entreno (reset)
        }
        ContextCompat.startForegroundService(this, i)
    }

    private fun startWorkout(type: String, nav: NavHostController) {
        // 1) Notificaciones Android 13+
        if (!hasNotifPermission()) {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        // 2) Ubicación
        if (!hasLocationPermission()) {
            locLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
            return
        }

        // 3) Permisos OK -> servicio + navegación
        startTrackingServiceNewWorkout()
        nav.navigate(Routes.sessionOf(type))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AppTheme {
                val nav = rememberNavController()
                val activity = this@MainActivity

                NavHost(navController = nav, startDestination = Routes.HOME) {

                    composable(Routes.HOME) {
                        HomeScreen(
                            onStartRun = { activity.startWorkout("RUN", nav) },
                            onStartBike = { activity.startWorkout("BIKE", nav) },
                            onOpenWorkout = { /* más adelante */ }
                        )
                    }

                    composable(
                        route = Routes.SESSION,
                        arguments = listOf(navArgument("type") { type = NavType.StringType })
                    ) { backStack ->
                        val type = backStack.arguments?.getString("type") ?: "RUN"

                        SessionScreen(
                            type = type,
                            onFinished = { nav.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

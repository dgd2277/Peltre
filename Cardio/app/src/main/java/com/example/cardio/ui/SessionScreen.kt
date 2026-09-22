package com.example.cardio.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cardio.data.WorkoutType
import com.example.cardio.tracking.TrackingViewModel
import kotlinx.coroutines.launch

@Composable
fun SessionScreen(
    type: String,
    onFinished: () -> Unit
) {
    val vm: TrackingViewModel = viewModel()
    val ui = vm.ui.collectAsState().value
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val workoutType = if (type == "BIKE") WorkoutType.BIKE else WorkoutType.RUN

    // Si la ubicación está apagada el Service publica error; mostramos diálogo
    val showLocDialog = ui.error?.contains("Ubicación desactivada", ignoreCase = true) == true

    if (showLocDialog) {
        AlertDialog(
            onDismissRequest = { /* No hacemos nada; se limpia al reintentar */ },
            title = { Text("Ubicación desactivada") },
            text = { Text("Activa la ubicación para continuar registrando el recorrido.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                ) { Text("Abrir ajustes") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        // Reintentar: cuando el usuario vuelva con la ubicación activada
                        vm.resume()
                    }
                ) { Text("Reintentar") }
            }
        )
    }

    Scaffold { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (workoutType == WorkoutType.RUN) "Correr" else "Bici",
                style = MaterialTheme.typography.titleLarge
            )

            ui.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Text("Distancia")
            Text(ui.distanceKmStr + " km", style = MaterialTheme.typography.displayMedium)

            Text("Velocidad media")
            Text(ui.paceKmhStr + " km/h", style = MaterialTheme.typography.headlineLarge)

            Text("Tiempo")
            Text(ui.timeStr, style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (ui.isTracking) {
                    Button(onClick = { vm.pause() }) { Text("Pausar") }
                } else {
                    Button(onClick = { vm.resume() }) { Text("Reanudar") }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            vm.finish(workoutType)   // guarda con valores del Service
                            onFinished()
                        }
                    }
                ) { Text("Finalizar") }
            }
        }
    }
}

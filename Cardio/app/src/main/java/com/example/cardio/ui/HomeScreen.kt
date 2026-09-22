package com.example.cardio.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cardio.data.*
import com.example.cardio.ui.vm.HomeViewModel
import java.text.SimpleDateFormat
import java.util.*
import java.util.Locale


@Composable
fun HomeScreen(
    onStartRun: () -> Unit,
    onStartBike: () -> Unit,
    onOpenWorkout: (Long) -> Unit
) {
    val vm: HomeViewModel = viewModel()
    val workouts by vm.workouts.collectAsState(emptyList())
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Scaffold(
        floatingActionButton = {
            var expanded by remember { mutableStateOf(false) }
            Box {
                // Versión compatible: contenido en el slot 'content'
                ExtendedFloatingActionButton(onClick = { expanded = true }) {
                    Text("Nuevo ejercicio")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Correr") },
                        onClick = { expanded = false; onStartRun() }
                    )
                    DropdownMenuItem(
                        text = { Text("Bici") },
                        onClick = { expanded = false; onStartBike() }
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            items(workouts, key = { it.id }) { w ->
                WorkoutItem(w = w, fmt = fmt, onClick = { onOpenWorkout(w.id) })
            }
        }
    }
}

@Composable
private fun WorkoutItem(w: Workout, fmt: SimpleDateFormat, onClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clickable { expanded = !expanded; onClick() }
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "${if (w.type == WorkoutType.RUN) "Correr" else "Bici"} · ${fmt.format(Date(w.dateUtc))}",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(6.dp))
            Text(String.format(Locale.getDefault(), "Distancia: %.2f km", w.distanceM / 1000.0))
            Text(String.format(Locale.getDefault(), "Media: %.1f km/h", w.avgSpeedKmh))
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text("Toca para ver detalles y gráficas…")
            }
        }
    }
}

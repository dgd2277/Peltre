package com.example.restomp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.*
import com.example.restomp.theme.RestompTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RestompTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WallpaperApp()
                }
            }
        }
    }
}

@Composable
fun WallpaperApp() {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val coroutineScope = rememberCoroutineScope()

    var imageCount by remember { mutableStateOf(prefs.imageUris.size) }
    var isEnabled by remember { mutableStateOf(prefs.isEnabled) }
    var intervalMinutes by remember { mutableStateOf(prefs.intervalMinutes) }
    var isRandom by remember { mutableStateOf(prefs.isRandom) }
    var isProcessing by remember { mutableStateOf(false) }

    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(isEnabled) {
        while(true) {
            currentTime = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }

    fun scheduleWork(enabled: Boolean, interval: Int) {
        val workManager = WorkManager.getInstance(context)
        if (enabled) {
            val finalInterval = if (interval < 15) 15 else interval
            val workRequest = PeriodicWorkRequestBuilder<WallpaperWorker>(
                finalInterval.toLong(), TimeUnit.MINUTES
            ).build()
            // Using REPLACE ensures the timer resets when we toggle or change interval
            workManager.enqueueUniquePeriodicWork(
                "wallpaper_work",
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                workRequest
            )
            prefs.lastChangeTimeMillis = System.currentTimeMillis()
        } else {
            workManager.cancelUniqueWork("wallpaper_work")
        }
    }

    val pickVisualMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            isProcessing = true
            coroutineScope.launch {
                val savedPaths = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    // Clear old files
                    val oldPaths = prefs.imageUris
                    oldPaths.forEach { File(it).delete() }

                    uris.forEachIndexed { index, uri ->
                        try {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            val file = File(context.filesDir, "wallpaper_$index.jpg")
                            val outputStream = FileOutputStream(file)
                            inputStream?.copyTo(outputStream)
                            inputStream?.close()
                            outputStream.close()
                            savedPaths.add(file.absolutePath)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    prefs.imageUris = savedPaths
                    prefs.currentIndex = 0
                }
                imageCount = savedPaths.size
                isProcessing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Restomp", style = MaterialTheme.typography.headlineMedium)
        Text(text = "Cambiador de Fondos Automático", style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(32.dp))

        Text("Fotos listas para usar: $imageCount", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                pickVisualMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !isProcessing
        ) {
            Text(if (isProcessing) "Copiando fotos localmente..." else "Seleccionar Fotos de la Galería")
        }
        Text(text = "Puedes seleccionar varias fotos a la vez manteniendo pulsado.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))

        Spacer(modifier = Modifier.height(32.dp))

        Text("Intervalo de cambio: $intervalMinutes minutos (mínimo 15)", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = intervalMinutes.toFloat(),
            onValueChange = { 
                var newInterval = it.roundToInt()
                if (newInterval < 15) newInterval = 15
                intervalMinutes = newInterval
            },
            onValueChangeFinished = {
                prefs.intervalMinutes = intervalMinutes
                if (isEnabled) scheduleWork(true, intervalMinutes)
            },
            valueRange = 15f..1440f
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Random or Sequential
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("En orden", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = isRandom,
                onCheckedChange = { 
                    isRandom = it
                    prefs.isRandom = it
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text("Aleatorio", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Enable / Disable
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Activar cambio automático", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.width(16.dp))
            Switch(
                checked = isEnabled,
                onCheckedChange = {
                    isEnabled = it
                    prefs.isEnabled = it
                    scheduleWork(it, intervalMinutes)
                }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Countdown Timer
        val nextChangeTime = prefs.lastChangeTimeMillis + (intervalMinutes * 60L * 1000L)
        val remainingMillis = nextChangeTime - currentTime
        val timeDisplay = if (isEnabled && prefs.lastChangeTimeMillis > 0) {
            if (remainingMillis > 0) {
                val m = (remainingMillis / 1000) / 60
                val s = (remainingMillis / 1000) % 60
                "Próximo cambio en: ${m}m ${s}s (Aprox)"
            } else {
                "Próximo cambio en: Calculando..."
            }
        } else if (isEnabled) {
            "Próximo cambio en: Pendiente..."
        } else {
            "Cambio automático desactivado"
        }
        
        Text(text = timeDisplay, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

        Spacer(modifier = Modifier.height(32.dp))

        // Test Now Button
        Button(
            onClick = {
                val workManager = WorkManager.getInstance(context)
                val oneTimeRequest = OneTimeWorkRequestBuilder<WallpaperWorker>().build()
                workManager.enqueue(oneTimeRequest)
                prefs.lastChangeTimeMillis = System.currentTimeMillis()
            },
            enabled = imageCount > 0
        ) {
            Text("Probar Cambio Ahora")
        }
    }
}

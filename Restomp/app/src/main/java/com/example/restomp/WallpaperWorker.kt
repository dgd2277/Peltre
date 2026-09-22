package com.example.restomp

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlin.random.Random
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WallpaperWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = PreferencesManager(context)
        val files = prefs.imageUris // These will be absolute file paths now
        
        if (files.isEmpty() || !prefs.isEnabled) {
            return@withContext Result.success()
        }

        val nextIndex = if (prefs.isRandom) {
            Random.nextInt(files.size)
        } else {
            val idx = prefs.currentIndex + 1
            if (idx >= files.size) 0 else idx
        }
        
        prefs.currentIndex = nextIndex
        val filePath = files[nextIndex]
        
        try {
            val file = File(filePath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    val wallpaperManager = WallpaperManager.getInstance(context)
                    wallpaperManager.setBitmap(bitmap)
                    prefs.lastChangeTimeMillis = System.currentTimeMillis()
                }
            } else {
                return@withContext Result.failure()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext Result.retry()
        }

        return@withContext Result.success()
    }
}

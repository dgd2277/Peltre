package com.example.myapplication

import com.example.myapplication.overlay.OverlayService
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _: Boolean -> /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ya no necesitamos setContentView(R.layout.activity_main) porque la app se cerrará de inmediato
        // setContentView(R.layout.activity_main)

        if (Build.VERSION.SDK_INT >= 33) {
            requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Iniciar el servicio automáticamente si hay permiso, si no, pedirlo.
        ensureOverlayPermission {
            startOverlayServiceAndFinish()
        }
    }

    private fun ensureOverlayPermission(onGranted: () -> Unit) {
        if (Settings.canDrawOverlays(this)) {
            onGranted()
        } else {
            Toast.makeText(this, "Concede permiso para dibujar sobre otras apps", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            startOverlayServiceAndFinish()
        } else {
            Toast.makeText(this, "Permiso no concedido", Toast.LENGTH_SHORT).show()
            finish() // Cerramos igual si no da permiso
        }
    }

    private fun startOverlayServiceAndFinish() {
        val i = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(i)
        } else {
            startService(i)
        }
        // No llamamos a Toast aquí para que sea más silencioso
        finish() // Cerramos la actividad para que sea transparente para el usuario
    }
    
    override fun onResume() {
        super.onResume()
        // No hace falta hacer nada en onResume porque onCreate maneja el flujo principal
    }

}

package com.example.myapplication.overlay

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.myapplication.MainActivity

class BlackScreenTileService : TileService() {

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return

        if (Settings.canDrawOverlays(this)) {
            val intent = Intent(this, OverlayService::class.java)
            if (OverlayService.isRunning) {
                // Si el servicio está corriendo, lo detenemos
                stopService(intent)
                tile.state = Tile.STATE_INACTIVE
            } else {
                // Si no, lo iniciamos
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
                tile.state = Tile.STATE_ACTIVE
            }
        } else {
            // Sin permiso, abrimos la app principal para pedirlo
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivityAndCollapse(intent)
        }
        tile.updateTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        
        // Actualizamos el estado del tile (iluminado o apagado) según si corre el servicio
        if (OverlayService.isRunning) {
            tile.state = Tile.STATE_ACTIVE
        } else {
            tile.state = Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}

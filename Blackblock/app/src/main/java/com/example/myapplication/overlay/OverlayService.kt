package com.example.myapplication.overlay

import android.app.*
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.view.ContextThemeWrapper
import androidx.core.app.NotificationCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import android.content.ComponentName
import android.service.quicksettings.TileService
import kotlin.math.abs
import kotlin.math.roundToInt

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var blackOverlayView: View? = null
    private var chatHeadView: View? = null
    private lateinit var overlayParams: WindowManager.LayoutParams
    private lateinit var headParams: WindowManager.LayoutParams
    private var overlayVisible = false

    companion object {
        var isRunning = false
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                // Quitamos la pantalla negra si se bloquea la pantalla
                removeOverlay()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        updateTileState()
        
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotificationChannel()

        // 👉 Tipo SPECIAL_USE
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                1001,
                buildNotification(),
                1073741824 // ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE value
            )
        } else {
            startForeground(1001, buildNotification())
        }



        setupOverlay()
        setupChatHead()
        
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        registerReceiver(screenOffReceiver, filter)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        updateTileState()
        
        removeOverlay()
        chatHeadView?.let { safeRemove(it) }
        chatHeadView = null
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (e: Exception) {}
    }
    
    private fun updateTileState() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            TileService.requestListeningState(
                this,
                ComponentName(this, BlackScreenTileService::class.java)
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                "overlay_channel",
                "Servicio Activo",
                NotificationManager.IMPORTANCE_MIN
            )
            ch.setShowBadge(false)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        // Eliminamos el setOngoing, el título aparatoso y el texto para hacerlo lo más silencioso posible
        return NotificationCompat.Builder(this, "overlay_channel")
            .setSmallIcon(android.R.color.transparent)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun setupOverlay() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                removeOverlay()
                return true
            }
        })

        blackOverlayView = View(this).apply {
            setBackgroundColor(0xFF000000.toInt())
            alpha = 1f
            systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
                    
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                addOnLayoutChangeListener { v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                    if (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) {
                        v.systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, right - left, bottom - top))
                    }
                }
            }
                    
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, _ ->
                if (keyCode == android.view.KeyEvent.KEYCODE_BACK) {
                    // Consumimos el evento Atrás para bloquearlo, sin hacer nada.
                    true
                } else {
                    false
                }
            }
            
            setOnTouchListener { _, event ->
                detector.onTouchEvent(event)
                true // consume los toques
            }
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        overlayParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            (WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    or WindowManager.LayoutParams.FLAG_FULLSCREEN),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            screenOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
    }

    private fun showOverlay() {
        if (overlayVisible) return
        blackOverlayView?.let { wm.addView(it, overlayParams) }
        overlayVisible = true
    }

    private fun removeOverlay() {
        if (!overlayVisible) return
        blackOverlayView?.let { safeRemove(it) }
        overlayVisible = false
    }

    private fun setupChatHead() {
        val themeContext = ContextThemeWrapper(this, R.style.Theme_MyApplication)
        val inflater = LayoutInflater.from(themeContext)
        chatHeadView = inflater.inflate(R.layout.chat_head, null, false)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        headParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            (WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 300
        }

        wm.addView(chatHeadView, headParams)

        val fab = chatHeadView!!.findViewById<FloatingActionButton>(R.id.fabHead)
        // No usaremos el OnClickListener estándar en el fab porque lo gestionaremos en el OnTouchListener para saber si fue un click o un arrastre.

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        val touchSlop = 10
        
        val handler = Handler(Looper.getMainLooper())
        var isLongPress = false
        val longPressRunnable = Runnable {
            isLongPress = true
            Toast.makeText(this@OverlayService, "Servicio detenido", Toast.LENGTH_SHORT).show()
            stopSelf()
        }

        fab.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = headParams.x
                    initialY = headParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isLongPress = false
                    handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).roundToInt()
                    val dy = (event.rawY - initialTouchY).roundToInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        handler.removeCallbacks(longPressRunnable) // Cancela el long press si se mueve
                        headParams.x = initialX + dx
                        headParams.y = initialY + dy
                        wm.updateViewLayout(chatHeadView, headParams)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressRunnable) // Cancela el long press al soltar
                    
                    if (!isLongPress) {
                        val dx = (event.rawX - initialTouchX).roundToInt()
                        val dy = (event.rawY - initialTouchY).roundToInt()
                        // Si el movimiento fue mínimo, se considera un "click" o "tap"
                        if (abs(dx) <= touchSlop && abs(dy) <= touchSlop) {
                            view.performClick()
                            if (overlayVisible) removeOverlay() else showOverlay()
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun safeRemove(v: View) {
        try { wm.removeView(v) } catch (_: Exception) {}
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        removeOverlay()
        chatHeadView?.let { safeRemove(it) }
        stopSelf()
    }
}


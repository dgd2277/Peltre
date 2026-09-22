package com.example.myapplication2

import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_layout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<Button>(R.id.ATabla).setOnClickListener {
            startActivity(Intent(this, SecondActivity::class.java))
        }

        findViewById<Button>(R.id.btnGeneralHistory).setOnClickListener {
            startActivity(Intent(this, GeneralHistoryActivity::class.java))
        }

        // Observar niveles de fatiga
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.muscleFatigueLevels.collect { fatigueMap ->
                    updateMuscleColors(fatigueMap)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadFatigueData()
    }

    private fun updateMuscleColors(fatigueMap: Map<String, Float>) {
        for ((resName, fatigue) in fatigueMap) {
            val resId = resources.getIdentifier(resName, "id", packageName)
            if (resId != 0) {
                val imageView = findViewById<ImageView>(resId)
                if (imageView != null) {
                    applyColorFilter(imageView, fatigue)
                }
            }
        }
    }

    private fun applyColorFilter(imageView: ImageView, fatigue: Float) {
        if (fatigue <= 0f) {
            imageView.clearColorFilter()
            return
        }

        // Color más intenso y opaco para que se vea perfectamente
        val red = (255 * fatigue).toInt().coerceIn(0, 255)
        val green = (255 * (1f - fatigue)).toInt().coerceIn(0, 255)
        val color = Color.argb(255, red, green, 0) // Sin transparencia para máximo contraste

        // SRC_ATOP dibuja el color directamente sobre los píxeles no transparentes de la imagen
        imageView.setColorFilter(color, PorterDuff.Mode.SRC_ATOP)
    }
}

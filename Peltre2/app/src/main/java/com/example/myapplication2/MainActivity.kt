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

        findViewById<Button>(R.id.btnProgram).setOnClickListener {
            startActivity(Intent(this, ProgramActivity::class.java))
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

    private val muscleMap = mapOf(
        "abdominales" to listOf(R.id.muscle_abdominales),
        "aductor" to listOf(R.id.muscle_aductor),
        "anconeo" to listOf(R.id.muscle_anconeo),
        "biceps_femoral" to listOf(R.id.muscle_biceps_femoral),
        "biceps_img" to listOf(R.id.muscle_biceps_img),
        "braquioradial" to listOf(R.id.muscle_braquioradial),
        "cuadriceps" to listOf(R.id.muscle_cuadriceps),
        "deltoide_anterior" to listOf(R.id.muscle_deltoide_anterior),
        "deltoide_medio" to listOf(R.id.muscle_deltoide_medio),
        "deltoides_posterior" to listOf(R.id.muscle_deltoides_posterior),
        "dorsal" to listOf(R.id.muscle_dorsal),
        "dorso" to listOf(R.id.muscle_dorso),
        "escaleno" to listOf(R.id.muscle_escaleno),
        "esternocleidomastoideo" to listOf(R.id.muscle_esternocleidomastoideo),
        "extensor_dedos" to listOf(R.id.muscle_extensor_dedos),
        "extensor_dedos_pie" to listOf(R.id.muscle_extensor_dedos_pie),
        "fascia_lata" to listOf(R.id.muscle_fascia_lata),
        "flexores_dedos" to listOf(R.id.muscle_flexores_dedos),
        "gemelo_externo" to listOf(R.id.muscle_gemelo_externo),
        "gemelo_interno" to listOf(R.id.muscle_gemelo_interno),
        "gluteo_mayor" to listOf(R.id.muscle_gluteo_mayor),
        "gluteo_medio" to listOf(R.id.muscle_gluteo_medio),
        "gluteo_menor" to listOf(R.id.muscle_gluteo_menor),
        "iliaco" to listOf(R.id.muscle_iliaco),
        "infraespinoso" to listOf(R.id.muscle_infraespinoso),
        "mano" to listOf(R.id.muscle_mano),
        "oblicuo_sup" to listOf(R.id.muscle_oblicuo_sup),
        "oblicuos_inferior" to listOf(R.id.muscle_oblicuos_inferior),
        "pectineo" to listOf(R.id.muscle_pectineo),
        "pectoral" to listOf(R.id.muscle_pectoral),
        "pectoral_suprior" to listOf(R.id.muscle_pectoral_suprior),
        "peroneo" to listOf(R.id.muscle_peroneo),
        "pie" to listOf(R.id.muscle_pie),
        "psoas" to listOf(R.id.muscle_psoas),
        "romboide" to listOf(R.id.muscle_romboide),
        "rotula" to listOf(R.id.muscle_rotula),
        "sartorio" to listOf(R.id.muscle_sartorio),
        "semimembranoso" to listOf(R.id.muscle_semimembranoso),
        "serrato" to listOf(R.id.muscle_serrato),
        "soleo" to listOf(R.id.muscle_soleo),
        "supinador" to listOf(R.id.muscle_supinador),
        "tibial" to listOf(R.id.muscle_tibial),
        "trapecio" to listOf(R.id.muscle_trapecio),
        "triceps_largo" to listOf(R.id.muscle_triceps_largo),
        "triceps_lateral" to listOf(R.id.muscle_triceps_lateral),
        "triceps_medial" to listOf(R.id.muscle_triceps_medial),
        "vasto_externo" to listOf(R.id.muscle_vasto_externo)
    )


        private fun updateMuscleColors(fatigueMap: Map<String, Float>) {
        for ((resName, fatigue) in fatigueMap) {
            val viewIds = muscleMap[resName] ?: continue
            for (id in viewIds) {
                val imageView = findViewById<ImageView>(id)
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



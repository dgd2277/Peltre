package com.example.myapplication2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication2.data.DataTransferManager
import com.example.myapplication2.data.Muscle
import com.example.myapplication2.data.launchDataTransfer
import kotlinx.coroutines.launch

class ProgramActivity : AppCompatActivity() {
    private val viewModel: ProgramViewModel by viewModels()
    private lateinit var transferManager: DataTransferManager
    private lateinit var adapter: ProgramAdapter
    private var allMuscles: List<Muscle> = emptyList()
    private var currentQuery: String = ""
    private var includeBaseOnExerciseExport = false

    private val exportExercisesLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.exportExercises(uri, includeBase = includeBaseOnExerciseExport) }
        }
    }

    private val importExercisesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.importExercises(uri) }
        }
    }

    private val exportProgramLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.exportProgram(uri) }
        }
    }

    private val importProgramLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.importProgram(uri) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_program)

        transferManager = DataTransferManager(this)

        findViewById<Button>(R.id.btnExerciseTransfer).setOnClickListener {
            showExerciseTransferDialog()
        }

        findViewById<Button>(R.id.btnProgramTransfer).setOnClickListener {
            showProgramTransferDialog()
        }

        val recyclerView = findViewById<RecyclerView>(R.id.programRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        adapter = ProgramAdapter(emptyList()) { muscle ->
            showMuscleDetailsDialog(muscle)
        }
        recyclerView.adapter = adapter

        findViewById<View>(R.id.searchBar).bindSearchBar("Buscar músculo...") { query ->
            currentQuery = query
            applySearchFilter()
        }

        viewModel.loadMuscles()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.muscles.collect { list ->
                    allMuscles = list
                    applySearchFilter()
                }
            }
        }
    }

    private fun applySearchFilter() {
        val q = currentQuery.normalizeForSearch()
        val filtered = if (q.isEmpty()) {
            allMuscles
        } else {
            allMuscles.filter { it.name.normalizeForSearch().contains(q) }
        }
        adapter.updateData(filtered)
    }

    private fun showMuscleDetailsDialog(muscle: com.example.myapplication2.data.Muscle) {
        lifecycleScope.launch {
            val exercises = viewModel.getExercisesForMuscle(muscle.id)
            
            val container = LinearLayout(this@ProgramActivity)
            container.orientation = LinearLayout.VERTICAL
            container.setPadding(48, 24, 48, 24)

            // Edit Target Volume
            val volumeLabel = TextView(this@ProgramActivity)
            volumeLabel.text = "Volumen Objetivo:"
            container.addView(volumeLabel)

            val volumeInput = EditText(this@ProgramActivity)
            volumeInput.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            volumeInput.setText(muscle.targetVolume.toString())
            container.addView(volumeInput)

            // List of exercises
            val exercisesLabel = TextView(this@ProgramActivity)
            exercisesLabel.text = "\nEjercicios vinculados:"
            exercisesLabel.setTypeface(null, android.graphics.Typeface.BOLD)
            container.addView(exercisesLabel)

            if (exercises.isEmpty()) {
                val emptyLabel = TextView(this@ProgramActivity)
                emptyLabel.text = "Ninguno"
                container.addView(emptyLabel)
            } else {
                for ((ex, pct) in exercises) {
                    val exText = TextView(this@ProgramActivity)
                    exText.text = "- ${ex.name} (${pct}%)"
                    container.addView(exText)
                }
            }

            val scrollView = android.widget.ScrollView(this@ProgramActivity)
            scrollView.addView(container)

            AlertDialog.Builder(this@ProgramActivity)
                .setTitle(muscle.name)
                .setView(scrollView)
                .setPositiveButton("Guardar") { _, _ ->
                    val newVol = volumeInput.text.toString().replace(',', '.').toFloatOrNull()
                    if (newVol != null && newVol > 0f) {
                        viewModel.updateTargetVolume(muscle, newVol)
                        Toast.makeText(this@ProgramActivity, "Volumen actualizado", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@ProgramActivity, "Introduce un volumen mayor que 0", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cerrar", null)
                .show()
        }
    }

    private fun showExerciseTransferDialog() {
        val options = arrayOf("Exportar ejercicios añadidos", "Importar ejercicios")
        AlertDialog.Builder(this)
            .setTitle("Ejercicios")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startExerciseExport()
                    1 -> importExercisesLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun startExerciseExport() {
        lifecycleScope.launch {
            val addedCount = transferManager.getAddedExercisesCount()
            if (addedCount > 0) {
                includeBaseOnExerciseExport = false
                exportExercisesLauncher.launch("peltre_ejercicios.json")
            } else {
                AlertDialog.Builder(this@ProgramActivity)
                    .setTitle("Sin ejercicios añadidos")
                    .setMessage("No has añadido ejercicios propios todavía. ¿Quieres exportar todos los ejercicios actuales?")
                    .setPositiveButton("Exportar todos") { _, _ ->
                        includeBaseOnExerciseExport = true
                        exportExercisesLauncher.launch("peltre_ejercicios.json")
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private fun showProgramTransferDialog() {
        val options = arrayOf("Exportar programa", "Importar programa")
        AlertDialog.Builder(this)
            .setTitle("Programa")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> exportProgramLauncher.launch("peltre_programa.json")
                    1 -> importProgramLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}

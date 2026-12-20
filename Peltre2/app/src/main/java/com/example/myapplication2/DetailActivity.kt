package com.example.myapplication2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {
    private val viewModel: DetailViewModel by viewModels()
    private var exerciseId: Long = -1L
    private lateinit var historyAdapter: HistoryAdapter
    private var allHistoryItems: List<HistoryItem> = emptyList()
    private var currentQuery: String = ""

    private val pickImageLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        if (uri != null) {
            // Persist permission to read this URI later
            contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val imageView = findViewById<ImageView>(R.id.itemImageView)
            imageView.setImageURI(uri)
            viewModel.updateExerciseImage(uri.toString())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        exerciseId = intent.getLongExtra("exerciseId", -1L)
        val exerciseName = intent.getStringExtra("exerciseName")
        val exerciseImageResName = intent.getStringExtra("exerciseImage")

        findViewById<TextView>(R.id.itemNameTextView).text = exerciseName
        val imageView = findViewById<ImageView>(R.id.itemImageView)

        imageView.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        if (exerciseImageResName != null) {
            if (exerciseImageResName.startsWith("content://") || exerciseImageResName.startsWith("file://")) {
                imageView.setImageURI(android.net.Uri.parse(exerciseImageResName))
            } else {
                val resId = resources.getIdentifier(exerciseImageResName, "drawable", packageName)
                if (resId != 0) {
                    imageView.setImageResource(resId)
                }
            }
        }

        val historyRecyclerView: RecyclerView = findViewById(R.id.historyRecyclerView)
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyAdapter = HistoryAdapter(emptyList()) { set ->
            AlertDialog.Builder(this)
                .setTitle("Borrar Serie")
                .setMessage("¿Deseas borrar esta serie de ${set.reps} reps y ${set.weight} kg?")
                .setPositiveButton("Borrar") { _, _ ->
                    viewModel.deleteWorkoutSet(set.id)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
        historyRecyclerView.adapter = historyAdapter

        findViewById<View>(R.id.searchBar).bindSearchBar("Buscar fecha, reps o peso...") { query ->
            currentQuery = query
            applySearchFilter()
        }

        findViewById<Button>(R.id.addRowButton).setOnClickListener {
            showAddSetDialog()
        }

        findViewById<View>(R.id.editMusclesButton).setOnClickListener {
            showEditMusclesDialog()
        }

        findViewById<View>(R.id.deleteExerciseButton).setOnClickListener {
            confirmDeleteExercise()
        }

        viewModel.loadExerciseData(exerciseId)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.historyItems.collect { items ->
                    allHistoryItems = items
                    applySearchFilter()
                }
            }
        }
    }

    private fun applySearchFilter() {
        val filtered = filterGroupedHistory(
            items = allHistoryItems,
            rawQuery = currentQuery,
            isHeader = { it is HistoryItem.Header },
            headerText = { (it as HistoryItem.Header).dateString },
            itemMatches = { entry, query ->
                val set = (entry as HistoryItem.SetItem).workoutSet
                "${set.reps} reps ${set.weight} kg".normalizeForSearch().contains(query)
            }
        )
        historyAdapter.updateData(filtered)
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menu?.add(0, 1, 0, "Borrar Ejercicio")?.setIcon(android.R.drawable.ic_menu_delete)?.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == 1) {
            confirmDeleteExercise()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun confirmDeleteExercise() {
        AlertDialog.Builder(this)
            .setTitle("Borrar Ejercicio")
            .setMessage("¿Estás seguro de que deseas borrar este ejercicio y todo su historial?")
            .setPositiveButton("Borrar") { _, _ ->
                lifecycleScope.launch {
                    viewModel.deleteExercise()
                    Toast.makeText(this@DetailActivity, "Ejercicio borrado", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showEditMusclesDialog() {
        val muscles = viewModel.allMuscles.value
        val currentCrossRefs = viewModel.musclesCrossRefs.value

        val container = android.widget.LinearLayout(this)
        container.orientation = android.widget.LinearLayout.VERTICAL
        container.setPadding(32, 24, 32, 32)

        val dialogSearchBar = layoutInflater.inflate(R.layout.view_search_bar, container, false)
        container.addView(dialogSearchBar)

        val inputFields = mutableMapOf<Long, EditText>()
        val muscleRows = mutableListOf<Pair<String, View>>()

        for (muscle in muscles) {
            val horizontalLayout = android.widget.LinearLayout(this)
            horizontalLayout.orientation = android.widget.LinearLayout.HORIZONTAL
            horizontalLayout.layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
            horizontalLayout.setPadding(0, 8, 0, 8)

            val textView = TextView(this)
            textView.text = muscle.name
            textView.layoutParams = android.widget.LinearLayout.LayoutParams(
                0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )

            val editText = EditText(this)
            editText.inputType = android.text.InputType.TYPE_CLASS_NUMBER
            val existingPercentage = currentCrossRefs.find { it.muscleId == muscle.id }?.percentage ?: 0
            editText.setText(existingPercentage.toString())
            editText.layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
            editText.minEms = 3

            horizontalLayout.addView(textView)
            horizontalLayout.addView(editText)
            container.addView(horizontalLayout)

            inputFields[muscle.id] = editText
            muscleRows.add(muscle.name.normalizeForSearch() to horizontalLayout)
        }

        dialogSearchBar.bindSearchBar("Buscar músculo...") { query ->
            val q = query.normalizeForSearch()
            for ((normalizedName, rowView) in muscleRows) {
                rowView.visibility = if (q.isEmpty() || normalizedName.contains(q)) View.VISIBLE else View.GONE
            }
        }

        val scrollView = android.widget.ScrollView(this)
        scrollView.addView(container)

        AlertDialog.Builder(this)
            .setTitle("Porcentajes de Afectación")
            .setView(scrollView)
            .setPositiveButton("Guardar") { _, _ ->
                val newCrossRefs = inputFields.mapNotNull { (muscleId, editText) ->
                    val percentage = editText.text.toString().toIntOrNull() ?: 0
                    if (percentage > 0) {
                        com.example.myapplication2.data.ExerciseMuscleCrossRef(exerciseId, muscleId, percentage)
                    } else null
                }
                viewModel.updateMuscleCrossRefs(exerciseId, newCrossRefs)
                Toast.makeText(this, "Porcentajes actualizados", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showAddSetDialog() {
        val dialogView = layoutInflater.inflate(R.layout.activity_dialog_layout, null)
        val firstNumberInput = dialogView.findViewById<EditText>(R.id.editText1)
        val secondNumberInput = dialogView.findViewById<EditText>(R.id.editText2)
        // Adjust dialog hints
        firstNumberInput.hint = "Repeticiones"
        secondNumberInput.hint = "Peso (kg)"

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialogView.findViewById<Button>(R.id.continueButton)?.setOnClickListener {
            if (firstNumberInput.text.isNotEmpty() && secondNumberInput.text.isNotEmpty()) {
                val reps = firstNumberInput.text.toString().toInt()
                val weight = secondNumberInput.text.toString().toFloat()

                viewModel.addWorkoutSet(exerciseId, reps, weight)

                // Clear inputs to add another set
                firstNumberInput.text.clear()
                secondNumberInput.text.clear()
                Toast.makeText(this, "Serie registrada. Añade otra o termina.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Por favor, rellena ambos campos", Toast.LENGTH_SHORT).show()
            }
        }

        dialogView.findViewById<Button>(R.id.finishButton)?.setOnClickListener {
            if (firstNumberInput.text.isNotEmpty() && secondNumberInput.text.isNotEmpty()) {
                val reps = firstNumberInput.text.toString().toInt()
                val weight = secondNumberInput.text.toString().toFloat()
                viewModel.addWorkoutSet(exerciseId, reps, weight)
            }
            dialog.dismiss()
        }

        dialog.show()
    }
}

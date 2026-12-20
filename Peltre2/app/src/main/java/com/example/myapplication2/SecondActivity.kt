package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication2.data.Exercise
import kotlinx.coroutines.launch

class SecondActivity : AppCompatActivity() {
    private val viewModel: SecondActivityViewModel by viewModels()
    private lateinit var adapter: ItemAdapter
    private var allExercises: List<Exercise> = emptyList()
    private var currentQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.second_main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recyclerView: RecyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = ItemAdapter(
            exercises = emptyList(),
            onItemClick = { exercise ->
                val intent = Intent(this, DetailActivity::class.java).apply {
                    putExtra("exerciseId", exercise.id)
                    putExtra("exerciseName", exercise.name)
                    putExtra("exerciseImage", exercise.imageResName)
                }
                startActivity(intent)
            },
            onItemLongClick = { exercise ->
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Borrar Ejercicio")
                    .setMessage("¿Estás seguro de que deseas borrar \"${exercise.name}\" y todo su historial?")
                    .setPositiveButton("Borrar") { _, _ ->
                        viewModel.deleteExercise(exercise.id)
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        )
        recyclerView.adapter = adapter

        findViewById<View>(R.id.searchBar).bindSearchBar("Buscar ejercicio...") { query ->
            currentQuery = query
            applySearchFilter()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.exercises.collect { exercises ->
                    allExercises = exercises.sortedBy { it.name.normalizeForSearch() }
                    applySearchFilter()
                }
            }
        }

        findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAddExercise).setOnClickListener {
            val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            builder.setTitle("Nuevo Ejercicio")
            val input = android.widget.EditText(this)
            input.hint = "Nombre del ejercicio"
            builder.setView(input)
            builder.setPositiveButton("Añadir") { dialog, _ ->
                val name = input.text.toString()
                if (name.isNotBlank()) {
                    lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val db = com.example.myapplication2.data.AppDatabase.getDatabase(this@SecondActivity)
                        db.exerciseDao().insertExercise(com.example.myapplication2.data.Exercise(name = name, imageResName = "defaultstatusicon"))
                    }
                }
                dialog.dismiss()
            }
            builder.setNegativeButton("Cancelar") { dialog, _ -> dialog.cancel() }
            builder.show()
        }
    }

    private fun applySearchFilter() {
        val q = currentQuery.normalizeForSearch()
        val filtered = if (q.isEmpty()) {
            allExercises
        } else {
            allExercises.filter { it.name.normalizeForSearch().contains(q) }
        }
        adapter.updateData(filtered)
    }
}

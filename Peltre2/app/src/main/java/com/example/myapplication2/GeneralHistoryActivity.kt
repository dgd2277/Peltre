package com.example.myapplication2

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class GeneralHistoryActivity : AppCompatActivity() {
    private val viewModel: GeneralHistoryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_general_history)

        val historyRecyclerView = findViewById<RecyclerView>(R.id.generalHistoryRecyclerView)
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        val historyAdapter = GeneralHistoryAdapter(emptyList()) { set ->
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Borrar Serie")
                .setMessage("Deseas borrar esta serie de  ( reps y  kg)?")
                .setPositiveButton("Borrar") { _, _ ->
                    viewModel.deleteWorkoutSet(set.setId)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
        historyRecyclerView.adapter = historyAdapter

        viewModel.loadHistory()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.historyItems.collect { items ->
                    historyAdapter.updateData(items)
                }
            }
        }
    }
}


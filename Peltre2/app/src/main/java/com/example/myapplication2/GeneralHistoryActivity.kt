package com.example.myapplication2

import android.os.Bundle
import android.view.View
import android.widget.Button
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
import com.example.myapplication2.data.launchDataTransfer
import kotlinx.coroutines.launch

class GeneralHistoryActivity : AppCompatActivity() {
    private val viewModel: GeneralHistoryViewModel by viewModels()
    private lateinit var transferManager: DataTransferManager
    private lateinit var historyAdapter: GeneralHistoryAdapter
    private var allHistoryItems: List<GeneralHistoryItem> = emptyList()
    private var currentQuery: String = ""

    private val exportHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.exportHistory(uri) }
        }
    }

    private val importHistoryLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            launchDataTransfer { transferManager.importHistory(uri) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_general_history)

        transferManager = DataTransferManager(this)

        findViewById<Button>(R.id.btnHistoryTransfer).setOnClickListener {
            showHistoryTransferDialog()
        }

        val historyRecyclerView = findViewById<RecyclerView>(R.id.generalHistoryRecyclerView)
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyAdapter = GeneralHistoryAdapter(emptyList()) { set ->
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Borrar Serie")
                .setMessage("¿Deseas borrar esta serie de ${set.exerciseName} (${set.reps} reps y ${set.weight} kg)?")
                .setPositiveButton("Borrar") { _, _ ->
                    viewModel.deleteWorkoutSet(set.setId)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
        historyRecyclerView.adapter = historyAdapter

        findViewById<View>(R.id.searchBar).bindSearchBar("Buscar ejercicio o fecha...") { query ->
            currentQuery = query
            applySearchFilter()
        }

        viewModel.loadHistory()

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
            isHeader = { it is GeneralHistoryItem.Header },
            headerText = { (it as GeneralHistoryItem.Header).dateString },
            itemMatches = { entry, query ->
                val set = entry as GeneralHistoryItem.SetItem
                set.exerciseName.normalizeForSearch().contains(query) ||
                    "${set.reps} reps ${set.weight} kg".normalizeForSearch().contains(query)
            }
        )
        historyAdapter.updateData(filtered)
    }

    private fun showHistoryTransferDialog() {
        val options = arrayOf("Exportar historial", "Importar historial")
        AlertDialog.Builder(this)
            .setTitle("Historial")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> exportHistoryLauncher.launch("peltre_historial.json")
                    1 -> importHistoryLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}


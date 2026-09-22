package com.example.myapplication2

import android.app.AlertDialog
import android.icu.text.SimpleDateFormat
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date
import java.util.Locale

class DetailActivity : AppCompatActivity() {

    private lateinit var tableLayout: TableLayout
    private var totalResult = 0 // Variable para acumular los resultados
    private var accumulatedOperations = "" // Variable para almacenar las operaciones concatenadas
    private var itemId: String? = null // Guardará el ID del ítem actual

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        // Recuperar el TableLayout
        tableLayout = findViewById(R.id.tableLayout)

        // Obtener el identificador único del item
        itemId = intent.getStringExtra("itemId") // O el tipo de dato que sea
        if (itemId == null) {
            Toast.makeText(this, "ID del item no disponible", Toast.LENGTH_SHORT).show()
            return
        }

        // Cargar los datos de la tabla guardados
        loadTableData()

        // Configuración de botones y vistas
        findViewById<Button>(R.id.addRowButton)?.setOnClickListener {
            totalResult = 0
            accumulatedOperations = ""
            showCustomDialog()
        }

        val itemName = intent.getStringExtra("itemName")
        val itemImageResId = intent.getIntExtra("itemImage", -1)

        findViewById<TextView>(R.id.itemNameTextView)?.text = itemName
        if (itemImageResId != -1) {
            findViewById<ImageView>(R.id.itemImageView)?.setImageResource(itemImageResId)
        }
    }

    // Función que muestra el cuadro de diálogo
    private fun showCustomDialog() {
        val dialogView = layoutInflater.inflate(R.layout.activity_dialog_layout, null)
        val firstNumberInput = dialogView.findViewById<EditText>(R.id.editText1)
        val secondNumberInput = dialogView.findViewById<EditText>(R.id.editText2)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialogView.findViewById<Button>(R.id.continueButton)?.setOnClickListener {
            if (firstNumberInput.text.isNotEmpty() && secondNumberInput.text.isNotEmpty()) {
                val firstNumber = firstNumberInput.text.toString().toInt()
                val secondNumber = secondNumberInput.text.toString().toInt()
                val result = firstNumber * secondNumber

                totalResult += result

                // Si ya hay operaciones previas, concatenar con "+"
                if (accumulatedOperations.isNotEmpty()) {
                    accumulatedOperations += " + "
                }
                accumulatedOperations += "$firstNumber x $secondNumber"

                dialog.dismiss()
                showCustomDialog()
            } else {
                Toast.makeText(this, "Por favor, rellena ambos campos", Toast.LENGTH_SHORT).show()
            }

        }

        // Botón "Terminar" - Añade una fila a la tabla con el resultado final
        dialogView.findViewById<Button>(R.id.finishButton)?.setOnClickListener {
            if (firstNumberInput.text.isNotEmpty() && secondNumberInput.text.isNotEmpty()) {
                val firstNumber = firstNumberInput.text.toString().toInt()
                val secondNumber = secondNumberInput.text.toString().toInt()
                val result = firstNumber * secondNumber

                totalResult += result
                if (accumulatedOperations.isNotEmpty()) {
                    accumulatedOperations += " + "
                }
                accumulatedOperations += "$firstNumber x $secondNumber"

                val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                addRowToTable(accumulatedOperations, totalResult, currentDate)
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Por favor, rellena ambos campos", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }
    private fun markItemAsModified(itemId: String?) {
        if (itemId == null) return

        val sharedPreferences = getSharedPreferences("tableData", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        val lastModificationTime = sharedPreferences.getLong("last_modified_$itemId", 0L)
        val currentTime = System.currentTimeMillis()

        // Revisar si la última modificación fue hace menos de una semana
        val oneWeekMillis = 7 * 24 * 60 * 60 * 1000
        if (currentTime - lastModificationTime < oneWeekMillis) {
            // Segunda modificación en menos de una semana
            editor.putBoolean("second_modification_$itemId", true)
        } else {
            // Primera modificación, reiniciar el contador de segunda modificación
            editor.putBoolean("second_modification_$itemId", false)
        }

        // Guardar la nueva fecha de modificación
        editor.putLong("last_modified_$itemId", currentTime)
        editor.apply()
    }


    // Función que añade una fila a la tabla
    // Asegúrate de que la función `addRowToTable` acepte correctamente 3 parámetros:
    // Modificar para aceptar el tercer parámetro 'date'
    private fun addRowToTable(operations: String, result: Int, date: String) {
        // Crear una nueva fila
        val newRow = TableRow(this)

        // Crear TextView para la fecha
        val dateTextView = TextView(this)
        dateTextView.text = date

        // Crear TextView para las operaciones concatenadas
        val calculationsTextView = TextView(this)
        calculationsTextView.text = operations

        // Crear TextView para el resultado final
        val resultTextView = TextView(this)
        resultTextView.text = result.toString()

        // Añadir los TextViews a la fila
        newRow.addView(dateTextView)
        newRow.addView(calculationsTextView)
        newRow.addView(resultTextView)

        // Añadir la fila a la tabla
        tableLayout.addView(newRow)
        markItemAsModified(itemId)
    }

    private fun loadTableData() {
        if (itemId == null) return

        // Recuperar los datos guardados de SharedPreferences para este itemId
        val sharedPreferences = getSharedPreferences("tableData", MODE_PRIVATE)
        val jsonString = sharedPreferences.getString("table_data_$itemId", null)

        // Si hay datos, los convertimos de JSON a una lista de objetos
        if (!jsonString.isNullOrEmpty()) {
            val gson = Gson()
            val type = object : TypeToken<List<TableRowData>>() {}.type
            val tableDataList: List<TableRowData> = gson.fromJson(jsonString, type)

            // Agregar cada fila de datos recuperada a la tabla
            for (tableRowData in tableDataList) {
                // Si tu función `addRowToTable()` acepta 3 parámetros (operation, result, date)
                addRowToTable(tableRowData.operation, tableRowData.result, tableRowData.date)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        saveTableData()
    }

    private fun saveTableData() {
        if (itemId == null) return

        val tableDataList = mutableListOf<TableRowData>()
        for (i in 1 until tableLayout.childCount) {
            val row = tableLayout.getChildAt(i) as TableRow
            val dateTextView = row.getChildAt(0) as TextView
            val operationTextView = row.getChildAt(1) as TextView
            val resultTextView = row.getChildAt(2) as TextView

            val tableRowData = TableRowData(
                date = dateTextView.text.toString(),
                operation = operationTextView.text.toString(),
                result = resultTextView.text.toString().toInt()
            )
            tableDataList.add(tableRowData)
        }

        val gson = Gson()
        val jsonString = gson.toJson(tableDataList)

        // Guardar los datos en SharedPreferences con una clave única para cada item
        val sharedPreferences = getSharedPreferences("tableData", MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putString("table_data_$itemId", jsonString)
        editor.apply()
    }

    // Modelo de datos para una fila de la tabla
    data class TableRowData(
        val date: String,
        val operation: String,
        val result: Int
    )
}

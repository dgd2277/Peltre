package com.example.myapplication2

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

data class Item(
    val name: String,
    val imageResId: Int,
    val id: String
)

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_layout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val button = findViewById<Button>(R.id.ATabla)

        button.setOnClickListener {
            val intent = Intent(this, SecondActivity::class.java)
            startActivity(intent)
        }
    }

    // Definir itemList como una variable de clase
    private val itemList = listOf(
        Item("Press Banca", R.drawable.pressbanca, "1"),
        Item("Sentadillas", R.drawable.sentadilla, "2"),
        Item("Ext Quadriceps", R.drawable.extquad, "3"),
        Item("Peso Muerto", R.drawable.pesomuerto, "4"),
        Item("Curl Femoral", R.drawable.curlfemoral, "5"),
        Item("Abducción", R.drawable.abduccion, "6"),
        Item("Dominada Supina", R.drawable.dominadasupina, "7"),
        Item("Dominada Prona", R.drawable.dominadaprona, "8"),
        Item("Curl Reverso", R.drawable.curlreverso, "9"),
        Item("Curl", R.drawable.curl, "10"),
        Item("Extensión Triceps", R.drawable.exttriceps, "11"),
        Item("Fondos", R.drawable.fondos, "12"),
        Item("Flexiones", R.drawable.flexiones, "13"),
        Item("Hip Thrust", R.drawable.hipthrust, "14"),
        Item("Patada", R.drawable.patadagluteo, "15"),
        Item("Oblicuos", R.drawable.oblicuos, "16"),
        Item("Aduccion", R.drawable.aduccion, "17"),
        Item("Abdominal", R.drawable.abdominal, "18"),
        Item("Prensa Horizontal", R.drawable.prensahorizontal, "20"),
        Item("Prensa Inclinado", R.drawable.prensainclinado, "21"),
        Item("Press Militar", R.drawable.prensamilitar, "22"),
        Item("Remo Polea", R.drawable.remopolea, "23"),
        Item("Tiro Vertical", R.drawable.tirovertical, "24")
    )

    private fun checkItemModifications(itemId: String) {
        val sharedPreferences = getSharedPreferences("tableData", MODE_PRIVATE)
        val lastModification = sharedPreferences.getLong("last_modified_$itemId", 0L)
        val secondModification = sharedPreferences.getBoolean("second_modification_$itemId", false)
        val currentTime = System.currentTimeMillis()

        val oneWeekMillis = 7 * 24 * 60 * 60 * 1000
        val itemStatusIcon: ImageView = findViewById(getStatusIconResourceId(itemId))

        if (currentTime - lastModification < oneWeekMillis) {
            if (secondModification) {
                itemStatusIcon.setImageResource(R.drawable.second_marker_icon)
            } else {
                itemStatusIcon.setImageResource(R.drawable.first_marker_icon)
            }
            itemStatusIcon.visibility = View.VISIBLE
        } else {
            itemStatusIcon.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        itemList.forEach { item ->
            checkItemModifications(item.id)
        }
    }

    private fun getStatusIconResourceId(itemId: String): Int {
        return when (itemId) {
            "1" -> R.id.pressBancaStatusIcon
            "2" -> R.id.squatsStatusIcon
                       // ... (añade el resto de los IDs de ítem)
            else -> R.id.defaultStatusIcon // O puedes devolver 0 si no quieres mostrar un icono
        }
    }
}

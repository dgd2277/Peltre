package com.example.myapplication2

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView


// Asegúrate de que estás importando la clase Item correctamente

class SecondActivity : AppCompatActivity() {
    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.second_main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Encontrar el RecyclerView en el layout
        val recyclerView: RecyclerView = findViewById(R.id.recyclerView)

        // Establecer un LayoutManager (puede ser vertical u horizontal)
        recyclerView.layoutManager = LinearLayoutManager(this)
    }

    override fun onResume() {
        super.onResume()
        
        val sharedPreferences = getSharedPreferences("tableData", MODE_PRIVATE)

        // Crear la lista de elementos (nombre e imagen) y ordenarla
        val itemList = listOf(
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

        // Encontrar el RecyclerView en el layout
        val recyclerView: RecyclerView = findViewById(R.id.recyclerView)

        // Configurar el Adapter y pasar un callback para manejar el clic en los elementos
        val adapter = ItemAdapter(itemList) { item ->
            // Cuando se hace clic en un elemento, abrir DetailActivity con los datos del item
            val intent = Intent(this, DetailActivity::class.java).apply {
                putExtra("itemName", item.name)
                putExtra("itemImage", item.imageResId)
                putExtra("itemId", item.id)
            }
            startActivity(intent)
        }
        recyclerView.adapter = adapter
    }
}
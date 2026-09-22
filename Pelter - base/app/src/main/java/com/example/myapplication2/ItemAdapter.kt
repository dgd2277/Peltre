package com.example.myapplication2

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView


class ItemAdapter(
    private val items: List<Item>,
    private val onItemClick: (Item) -> Unit
) : RecyclerView.Adapter<ItemAdapter.ItemViewHolder>() {

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val nameTextView: TextView = view.findViewById(R.id.textView)
        private val imageView: ImageView = view.findViewById(R.id.imageView)
        private val statusIcon: ImageView = view.findViewById(R.id.itemStatusIcon)

        fun bind(item: Item) {
            nameTextView.text = item.name
            imageView.setImageResource(item.imageResId)

            val sharedPreferences = itemView.context.getSharedPreferences("tableData", Context.MODE_PRIVATE)
            val lastModification = sharedPreferences.getLong("last_modified_${item.id}", 0L)
            val secondModification = sharedPreferences.getBoolean("second_modification_${item.id}", false)
            val currentTime = System.currentTimeMillis()

            val oneWeekMillis = 7 * 24 * 60 * 60 * 1000
            if (currentTime - lastModification < oneWeekMillis) {
                if (secondModification) {
                    statusIcon.setImageResource(R.drawable.second_marker_icon)
                } else {
                    statusIcon.setImageResource(R.drawable.first_marker_icon)
                }
                statusIcon.visibility = View.VISIBLE
            } else {
                statusIcon.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_list, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item) // Llama a la función bind para actualizar la vista

        holder.itemView.setOnClickListener {
            onItemClick(item) // Llama a la lambda function cuando se hace clic en el elemento
        }
    }

    override fun getItemCount(): Int = items.size
}
package com.example.myapplication2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication2.data.Exercise

class ItemAdapter(
    private var exercises: List<Exercise>,
    private val onItemClick: (Exercise) -> Unit,
    private val onItemLongClick: (Exercise) -> Unit = {}
) : RecyclerView.Adapter<ItemAdapter.ItemViewHolder>() {

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val nameTextView: TextView = view.findViewById(R.id.textView)
        private val imageView: ImageView = view.findViewById(R.id.imageView)
        private val statusIcon: ImageView = view.findViewById(R.id.itemStatusIcon)

        fun bind(exercise: Exercise) {
            nameTextView.text = exercise.name
            
            // Convert string resource name to int or load from URI
            val context = itemView.context
            if (exercise.imageResName.startsWith("content://") || exercise.imageResName.startsWith("file://")) {
                try {
                    imageView.setImageURI(android.net.Uri.parse(exercise.imageResName))
                    if (imageView.drawable == null) {
                        imageView.setImageResource(android.R.drawable.ic_menu_gallery)
                    }
                } catch (_: Exception) {
                    imageView.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            } else {
                val resId = context.resources.getIdentifier(exercise.imageResName, "drawable", context.packageName)
                if (resId != 0) {
                    imageView.setImageResource(resId)
                } else {
                    imageView.setImageResource(android.R.drawable.ic_menu_gallery)
                }
            }

            statusIcon.visibility = View.GONE // Eliminamos los marcadores antiguos por ahora
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_list, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val exercise = exercises[position]
        holder.bind(exercise)

        holder.itemView.setOnClickListener {
            onItemClick(exercise)
        }
        holder.itemView.setOnLongClickListener {
            onItemLongClick(exercise)
            true
        }
    }

    override fun getItemCount(): Int = exercises.size

    fun updateData(newExercises: List<Exercise>) {
        exercises = newExercises
        notifyDataSetChanged()
    }
}
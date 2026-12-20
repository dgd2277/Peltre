package com.example.myapplication2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication2.data.Muscle

class ProgramAdapter(
    private var muscles: List<Muscle>,
    private val onClick: (Muscle) -> Unit
) : RecyclerView.Adapter<ProgramAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameText: TextView = view.findViewById(R.id.muscleNameTextView)
        val volumeText: TextView = view.findViewById(R.id.targetVolumeTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_muscle, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val muscle = muscles[position]
        holder.nameText.text = muscle.name
        holder.volumeText.text = "Obj: ${muscle.targetVolume.toInt()}"
        
        holder.itemView.setOnClickListener {
            onClick(muscle)
        }
    }

    override fun getItemCount() = muscles.size

    fun updateData(newMuscles: List<Muscle>) {
        muscles = newMuscles
        notifyDataSetChanged()
    }
}

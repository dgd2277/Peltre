package com.example.myapplication2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GeneralHistoryAdapter(
    private var items: List<GeneralHistoryItem>,
    private val onSetLongClicked: (GeneralHistoryItem.SetItem) -> Unit = {}
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_SET = 1
    }

    class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dateText: TextView = view.findViewById(R.id.dateTextView)
    }

    class SetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val exerciseNameText: TextView = view.findViewById(R.id.exerciseNameTextView)
        val repsText: TextView = view.findViewById(R.id.repsTextView)
        val weightText: TextView = view.findViewById(R.id.weightTextView)
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is GeneralHistoryItem.Header -> TYPE_HEADER
            is GeneralHistoryItem.SetItem -> TYPE_SET
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            val view = inflater.inflate(R.layout.item_history_header, parent, false)
            HeaderViewHolder(view)
        } else {
            val view = inflater.inflate(R.layout.item_general_history_set, parent, false)
            SetViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is GeneralHistoryItem.Header -> {
                (holder as HeaderViewHolder).dateText.text = item.dateString
            }
            is GeneralHistoryItem.SetItem -> {
                val setHolder = holder as SetViewHolder
                setHolder.exerciseNameText.text = item.exerciseName
                setHolder.repsText.text = "${item.reps} reps"
                setHolder.weightText.text = "${item.weight} kg"
                setHolder.itemView.setOnLongClickListener {
                    onSetLongClicked(item)
                    true
                }
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<GeneralHistoryItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}

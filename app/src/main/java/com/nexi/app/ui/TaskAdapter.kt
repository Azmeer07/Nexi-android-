package com.nexi.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nexi.app.R
import com.nexi.app.data.Task
import com.nexi.app.databinding.ItemTaskBinding

class TaskAdapter(
    private var items: List<Task>,
    private val onToggle: (Task, Boolean) -> Unit,
    private val onDelete: (Task) -> Unit,
    private val onEdit: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TaskViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = items[position]
        val b = holder.binding
        val ctx = b.root.context

        b.tvTitle.text = task.title
        b.tvTitle.alpha = if (task.isDone) 0.5f else 1f

        if (task.description.isBlank()) {
            b.tvDesc.visibility = android.view.View.GONE
        } else {
            b.tvDesc.visibility = android.view.View.VISIBLE
            b.tvDesc.text = task.description
        }

        b.tvPriority.text = task.priority
        b.tvPriority.setTextColor(
            when (task.priority) {
                "High" -> ctx.getColor(R.color.nexi_danger)
                "Low" -> ctx.getColor(R.color.nexi_text_muted)
                else -> ctx.getColor(R.color.nexi_warning)
            }
        )

        b.tvDue.text = if (task.dueDate.isBlank()) "No due date" else "Due ${task.dueDate}"

        // Set the checkbox without firing the listener for recycled rows.
        b.cbDone.setOnCheckedChangeListener(null)
        b.cbDone.isChecked = task.isDone
        b.cbDone.setOnCheckedChangeListener { _, checked -> onToggle(task, checked) }

        b.btnDelete.setOnClickListener { onDelete(task) }
        b.root.setOnClickListener { onEdit(task) }
    }

    fun submit(newItems: List<Task>) {
        items = newItems
        notifyDataSetChanged()
    }
}

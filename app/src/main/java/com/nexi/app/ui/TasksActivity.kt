package com.nexi.app.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Task
import com.nexi.app.databinding.ActivityTasksBinding
import com.nexi.app.databinding.DialogTaskBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Use Case 2 — add, edit, complete and delete tasks, stored in Firestore. */
class TasksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasksBinding
    private lateinit var adapter: TaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTasksBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseRepo.isSignedIn()) { finish(); return }

        adapter = TaskAdapter(
            emptyList(),
            onToggle = { task, checked ->
                FirebaseRepo.setTaskDone(task.id, checked) { error ->
                    if (error != null) toast(error)
                    refresh()
                }
            },
            onDelete = { task -> confirmDelete(task) },
            onEdit = { task -> showTaskDialog(task) }
        )

        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter

        binding.fabAdd.setOnClickListener { showTaskDialog(null) }
    }

    override fun onResume() {
        super.onResume()
        if (FirebaseRepo.isSignedIn()) refresh()
    }

    private fun refresh() {
        binding.tvTaskSummary.text = "Loading…"
        FirebaseRepo.loadTasks { tasks, error ->
            if (error != null) {
                binding.tvTaskSummary.text = error
                return@loadTasks
            }
            adapter.submit(tasks)

            val pending = tasks.count { !it.isDone }
            val done = tasks.size - pending
            binding.tvTaskSummary.text = "$pending pending · $done completed"
            binding.tvEmpty.visibility = if (tasks.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Delete task")
            .setMessage("Delete \"${task.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                FirebaseRepo.deleteTask(task.id) { error ->
                    toast(error ?: "Task deleted")
                    refresh()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /** Shared sheet for creating a new task and editing an existing one. */
    private fun showTaskDialog(existing: Task?) {
        val d = DialogTaskBinding.inflate(layoutInflater)
        var chosenDate = existing?.dueDate ?: ""

        d.tvDialogTitle.text = if (existing == null) "New task" else "Edit task"
        existing?.let {
            d.etTitle.setText(it.title)
            d.etDesc.setText(it.description)
            when (it.priority) {
                "High" -> d.rbHigh.isChecked = true
                "Low" -> d.rbLow.isChecked = true
                else -> d.rbMedium.isChecked = true
            }
        }
        if (chosenDate.isNotBlank()) d.tvPickDate.text = chosenDate

        val dialog = AlertDialog.Builder(this).setView(d.root).create()

        d.tvPickDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    cal.set(year, month, day)
                    chosenDate = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                        .format(cal.time)
                    d.tvPickDate.text = chosenDate
                },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        d.btnCancel.setOnClickListener { dialog.dismiss() }

        d.btnSave.setOnClickListener {
            val title = d.etTitle.text.toString().trim()
            if (title.isEmpty()) {
                toast("Please enter a task title")
                return@setOnClickListener
            }
            val description = d.etDesc.text.toString().trim()
            val priority = when (d.rgPriority.checkedRadioButtonId) {
                d.rbHigh.id -> "High"
                d.rbLow.id -> "Low"
                else -> "Medium"
            }

            d.btnSave.isEnabled = false

            if (existing == null) {
                FirebaseRepo.addTask(title, description, chosenDate, priority) { error ->
                    if (error != null) {
                        d.btnSave.isEnabled = true
                        toast(error)
                    } else {
                        dialog.dismiss()
                        refresh()
                    }
                }
            } else {
                val updated = existing.copy(
                    title = title,
                    description = description,
                    dueDate = chosenDate,
                    priority = priority
                )
                FirebaseRepo.updateTask(updated) { error ->
                    if (error != null) {
                        d.btnSave.isEnabled = true
                        toast(error)
                    } else {
                        dialog.dismiss()
                        refresh()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

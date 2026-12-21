package com.nexi.app.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Note
import com.nexi.app.databinding.ActivityNotesBinding
import com.nexi.app.databinding.DialogNoteBinding

/** Use Case 3 — create, view, edit and delete notes, stored in Firestore. */
class NotesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotesBinding
    private lateinit var adapter: NoteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseRepo.isSignedIn()) { finish(); return }

        adapter = NoteAdapter(
            emptyList(),
            onOpen = { note -> showNoteDialog(note) },
            onDelete = { note -> confirmDelete(note) }
        )

        binding.rvNotes.layoutManager = LinearLayoutManager(this)
        binding.rvNotes.adapter = adapter

        binding.fabAdd.setOnClickListener { showNoteDialog(null) }
    }

    override fun onResume() {
        super.onResume()
        if (FirebaseRepo.isSignedIn()) refresh()
    }

    private fun refresh() {
        binding.tvNoteSummary.text = "Loading…"
        FirebaseRepo.loadNotes { notes, error ->
            if (error != null) {
                binding.tvNoteSummary.text = error
                return@loadNotes
            }
            adapter.submit(notes)
            binding.tvNoteSummary.text =
                if (notes.size == 1) "1 note saved" else "${notes.size} notes saved"
            binding.tvEmpty.visibility = if (notes.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun confirmDelete(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Delete note")
            .setMessage("Delete \"${note.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                FirebaseRepo.deleteNote(note.id) { error ->
                    toast(error ?: "Note deleted")
                    refresh()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showNoteDialog(existing: Note?) {
        val d = DialogNoteBinding.inflate(layoutInflater)
        d.tvDialogTitle.text = if (existing == null) "New note" else "Edit note"
        existing?.let {
            d.etTitle.setText(it.title)
            d.etContent.setText(it.content)
        }

        val dialog = AlertDialog.Builder(this).setView(d.root).create()
        d.btnCancel.setOnClickListener { dialog.dismiss() }

        d.btnSave.setOnClickListener {
            val title = d.etTitle.text.toString().trim()
            if (title.isEmpty()) {
                toast("Please enter a note title")
                return@setOnClickListener
            }
            val content = d.etContent.text.toString().trim()
            d.btnSave.isEnabled = false

            val callback: (String?) -> Unit = { error ->
                if (error != null) {
                    d.btnSave.isEnabled = true
                    toast(error)
                } else {
                    dialog.dismiss()
                    refresh()
                }
            }

            if (existing == null) FirebaseRepo.addNote(title, content, callback)
            else FirebaseRepo.updateNote(existing.id, title, content, callback)
        }

        dialog.show()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

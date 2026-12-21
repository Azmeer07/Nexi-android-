package com.nexi.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nexi.app.data.Note
import com.nexi.app.databinding.ItemNoteBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoteAdapter(
    private var items: List<Note>,
    private val onOpen: (Note) -> Unit,
    private val onDelete: (Note) -> Unit
) : RecyclerView.Adapter<NoteAdapter.NoteViewHolder>() {

    inner class NoteViewHolder(val binding: ItemNoteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val binding = ItemNoteBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NoteViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = items[position]
        val b = holder.binding

        b.tvTitle.text = note.title
        b.tvContent.text = if (note.content.isBlank()) "(empty note)" else note.content
        b.tvUpdated.text = "Updated " + SimpleDateFormat(
            "d MMM yyyy, h:mm a", Locale.getDefault()
        ).format(Date(note.updatedAt))

        b.root.setOnClickListener { onOpen(note) }
        b.btnDelete.setOnClickListener { onDelete(note) }
    }

    fun submit(newItems: List<Note>) {
        items = newItems
        notifyDataSetChanged()
    }
}

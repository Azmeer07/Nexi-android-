package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.databinding.ActivityProfileBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Use Case 5 — account details, activity totals and log out. */
class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseRepo.isSignedIn()) { finish(); return }

        binding.btnLogout.setOnClickListener { confirmLogout() }
    }

    override fun onResume() {
        super.onResume()
        if (FirebaseRepo.isSignedIn()) refresh()
    }

    private fun refresh() {
        FirebaseRepo.loadProfile { user ->
            if (user == null) return@loadProfile
            binding.tvName.text = user.name
            binding.tvEmail.text = user.email
            binding.tvJoined.text = "Member since " + SimpleDateFormat(
                "d MMMM yyyy", Locale.getDefault()
            ).format(Date(user.createdAt))
        }

        FirebaseRepo.loadStats { stats ->
            binding.tvStatTasksDone.text = "Tasks completed: ${stats.tasksDone}"
            binding.tvStatTasksPending.text = "Tasks pending: ${stats.tasksPending}"
            binding.tvStatNotes.text = "Notes saved: ${stats.notes}"
            binding.tvStatSessions.text =
                "Focus sessions completed: ${stats.sessionsCompleted}"
            binding.tvStatMinutes.text = "Total minutes focused: ${stats.focusMinutes}"
        }
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Log out")
            .setMessage("Log out of NEXI? Your data stays safe in your Firebase account.")
            .setPositiveButton("Log out") { _, _ ->
                FirebaseRepo.signOut()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

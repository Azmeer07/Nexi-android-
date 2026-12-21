package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Home Dashboard — welcome message, task summary and shortcuts. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseRepo.isSignedIn()) {
            goToLogin()
            return
        }

        binding.cardTasks.setOnClickListener { open(TasksActivity::class.java) }
        binding.cardNotes.setOnClickListener { open(NotesActivity::class.java) }
        binding.cardFocus.setOnClickListener { open(FocusActivity::class.java) }
        binding.cardProfile.setOnClickListener { open(ProfileActivity::class.java) }

        binding.tvDate.text =
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }

    override fun onResume() {
        super.onResume()
        if (!FirebaseRepo.isSignedIn()) return
        refresh()
    }

    private fun refresh() {
        FirebaseRepo.loadProfile { user ->
            val firstName = user?.name?.split(" ")?.firstOrNull().orEmpty()
            binding.tvGreeting.text =
                if (firstName.isBlank()) greeting() else "${greeting()}, $firstName"
        }

        FirebaseRepo.loadStats { stats ->
            binding.tvPendingCount.text = stats.tasksPending.toString()
            binding.tvDoneCount.text = stats.tasksDone.toString()
            binding.tvNotesCount.text = stats.notes.toString()
            binding.tvFocusCount.text = stats.sessionsCompleted.toString()
        }
    }

    private fun greeting(): String =
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }

    private fun open(target: Class<*>) = startActivity(Intent(this, target))

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}

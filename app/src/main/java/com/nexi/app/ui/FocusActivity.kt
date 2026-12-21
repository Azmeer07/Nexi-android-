package com.nexi.app.ui

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.databinding.ActivityFocusBinding
import java.util.Locale

/** Use Case 4 — start, pause, resume and complete a focus session. */
class FocusActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFocusBinding

    private var timer: CountDownTimer? = null
    private var selectedMinutes = 25
    private var millisLeft = 25 * 60 * 1000L
    private var running = false
    private var sessionStart = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFocusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!FirebaseRepo.isSignedIn()) { finish(); return }

        binding.rgLength.setOnCheckedChangeListener { _, checkedId ->
            if (running) return@setOnCheckedChangeListener
            selectedMinutes = when (checkedId) {
                binding.rb5.id -> 5
                binding.rb15.id -> 15
                else -> 25
            }
            millisLeft = selectedMinutes * 60 * 1000L
            updateClock()
        }

        binding.btnStartPause.setOnClickListener {
            if (running) pauseTimer() else startTimer()
        }

        binding.btnStop.setOnClickListener { confirmStop() }

        updateClock()
    }

    override fun onResume() {
        super.onResume()
        updateTotals()
    }

    private fun startTimer() {
        if (sessionStart == 0L) sessionStart = System.currentTimeMillis()

        timer = object : CountDownTimer(millisLeft, 1000) {
            override fun onTick(remaining: Long) {
                millisLeft = remaining
                updateClock()
            }

            override fun onFinish() {
                millisLeft = 0
                running = false
                updateClock()
                completeSession()
            }
        }.start()

        running = true
        binding.btnStartPause.text = "Pause"
        binding.tvStatus.text = "Focusing"
        lockLengthChoice(true)
    }

    private fun pauseTimer() {
        timer?.cancel()
        running = false
        binding.btnStartPause.text = "Resume"
        binding.tvStatus.text = "Paused"
    }

    private fun confirmStop() {
        if (sessionStart == 0L) {
            toast("No session running")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Stop session")
            .setMessage("End this session early? It will be saved as not completed.")
            .setPositiveButton("Stop") { _, _ -> stopEarly() }
            .setNegativeButton("Keep going", null)
            .show()
    }

    private fun stopEarly() {
        timer?.cancel()
        running = false

        val elapsedMinutes = ((System.currentTimeMillis() - sessionStart) / 60000L).toInt()
        FirebaseRepo.addFocusSession(
            elapsedMinutes, sessionStart, System.currentTimeMillis(), false
        ) { error ->
            if (error != null) toast(error) else toast("Session stopped")
            updateTotals()
        }

        resetTimer()
    }

    private fun completeSession() {
        val start = sessionStart
        val minutes = selectedMinutes

        FirebaseRepo.addFocusSession(
            minutes, start, System.currentTimeMillis(), true
        ) { error ->
            if (error != null) toast(error)
            updateTotals()
        }

        resetTimer()

        AlertDialog.Builder(this)
            .setTitle("Session complete")
            .setMessage("Nice work — $minutes minutes of focus recorded.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun resetTimer() {
        timer = null
        sessionStart = 0L
        millisLeft = selectedMinutes * 60 * 1000L
        binding.btnStartPause.text = "Start"
        binding.tvStatus.text = "Ready"
        lockLengthChoice(false)
        updateClock()
    }

    private fun lockLengthChoice(locked: Boolean) {
        binding.rb5.isEnabled = !locked
        binding.rb15.isEnabled = !locked
        binding.rb25.isEnabled = !locked
    }

    private fun updateClock() {
        val totalSeconds = millisLeft / 1000
        binding.tvTimer.text = String.format(
            Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60
        )
    }

    private fun updateTotals() {
        FirebaseRepo.loadSessions { sessions, error ->
            if (error != null) {
                binding.tvSessionsToday.text = error
                return@loadSessions
            }
            val completed = sessions.filter { it.completed }
            val minutes = completed.sumOf { it.durationMinutes }
            binding.tvSessionsToday.text =
                "${completed.size} completed sessions · $minutes minutes focused in total"
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}

package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.databinding.ActivityRegisterBinding

/** Use Case 1 — create an account with Firebase Authentication. */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.tvGoLogin.setOnClickListener { finish() }
    }

    private fun attemptRegister() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirm.text.toString()

        when {
            name.isEmpty() -> return toast("Please enter your name")
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                return toast("Please enter a valid email address")
            password.length < 6 -> return toast("Password must be at least 6 characters")
            password != confirm -> return toast("Passwords do not match")
        }

        setBusy(true)
        FirebaseRepo.register(
            name, email, password,
            onSuccess = {
                setBusy(false)
                toast("Welcome to NEXI, $name")
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            },
            onError = { message ->
                setBusy(false)
                toast(message)
            }
        )
    }

    private fun setBusy(busy: Boolean) {
        binding.btnRegister.isEnabled = !busy
        binding.btnRegister.text = if (busy) "Creating account…" else "Sign up"
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

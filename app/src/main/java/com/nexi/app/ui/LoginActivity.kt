package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.databinding.ActivityLoginBinding

/** Use Case 1 — log in with Firebase Authentication. */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            toast("Please enter your email and password")
            return
        }

        setBusy(true)
        FirebaseRepo.login(
            email, password,
            onSuccess = {
                setBusy(false)
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            },
            onError = { message ->
                setBusy(false)
                toast(message)
            }
        )
    }

    private fun setBusy(busy: Boolean) {
        binding.btnLogin.isEnabled = !busy
        binding.btnLogin.text = if (busy) "Logging in…" else "Log in"
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

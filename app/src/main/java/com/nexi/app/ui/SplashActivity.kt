package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo

/** Shows the NEXI name briefly, then opens Home or Login. */
class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            // Firebase Auth remembers the signed-in user between app launches.
            val next = if (FirebaseRepo.isSignedIn()) MainActivity::class.java
            else LoginActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1200)
    }
}

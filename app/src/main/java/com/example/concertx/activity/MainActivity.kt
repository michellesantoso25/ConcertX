package com.example.concertx.activity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.SessionManager

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val destination = if (SessionManager(this).isLoggedIn) HomeActivity::class.java else LoginActivity::class.java
        startActivity(Intent(this, destination))
        finish()
    }
}

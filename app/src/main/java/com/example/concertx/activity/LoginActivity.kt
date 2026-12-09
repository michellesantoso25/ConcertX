package com.example.concertx.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.setScreen
import com.example.concertx.toast

class LoginActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_login)

        db = DatabaseHelper(this)
        db.ensureAdminAccount()

        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<View>(R.id.tvRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            login()
        }
    }

    private fun login() {
        val username = findViewById<EditText>(R.id.etUsername).text.toString().trim()
        val password = findViewById<EditText>(R.id.etPassword).text.toString()

        val error = when {
            username.isEmpty() -> R.string.error_username_empty
            password.isEmpty() -> R.string.error_password_empty

            // TODO: panggil fungsi di DatabaseHelper
            db.login(username, password) == null -> R.string.error_invalid_login

            else -> null
        }

        if (error != null) return toast(error)

        val user = db.login(username, password) ?: return toast(R.string.error_invalid_login)

        if (user.username == DatabaseHelper.ADMIN_USERNAME) {
            com.example.concertx.SessionManager(this).saveSession(user.userId)
            startActivity(Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        // Akun biasa tetap verifikasi OTP sebelum memulai session.
        val intent = Intent(this, OtpActivity::class.java)
        intent.putExtra(OtpActivity.EXTRA_USER_ID, user.userId)
        startActivity(intent)
    }
}

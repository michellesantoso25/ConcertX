package com.example.concertx.activity

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.setScreen
import com.example.concertx.toast

class RegisterActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_register)

        db = DatabaseHelper(this)

        // Warna dan bold kata "Login" sudah diatur di layout (TextView terpisah),
        // jadi di sini cukup pasang klik.
        findViewById<android.view.View>(R.id.tvLogin).setOnClickListener { finish() }
        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnRegister).setOnClickListener {
            register()
        }
    }

    private fun register() {
        val username = findViewById<EditText>(R.id.etUsername)
            .text.toString().trim()

        val password = findViewById<EditText>(R.id.etPassword)
            .text.toString()

        val email = findViewById<EditText>(R.id.etEmail)
            .text.toString().trim()

        val phone = findViewById<EditText>(R.id.etPhone)
            .text.toString().trim()

        val error = when {
            username.isEmpty() || password.isEmpty() ||
                    email.isEmpty() || phone.isEmpty() ->
                R.string.error_all_fields

            db.isUsernameTaken(username) ->
                R.string.error_username_taken

            password.length < 5 ->
                R.string.error_password_short

            !EMAIL_REGEX.matches(email) ->
                R.string.error_email

            !PHONE_REGEX.matches(phone) ->
                R.string.error_phone

            else -> null
        }

        if (error != null) return toast(error)

        if (db.insertUser(username, password, email, phone) == -1L) {
            return toast(R.string.error_register_failed)
        }

        toast(R.string.register_success)
        finish()
    }

    private companion object {
        val EMAIL_REGEX =
            Regex("""^[^@\s]+@[^@\s.]+(\.[^@\s.]+)+$""")

        val PHONE_REGEX =
            Regex("^[0-9]{10,13}$")
    }
}
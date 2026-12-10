package com.example.concertx

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    val isLoggedIn get() = userId != -1

    /** ID user yang sedang login, atau -1 kalau belum ada session. */
    val userId get() = prefs.getInt(KEY_USER_ID, -1)

    fun saveSession(userId: Int) {
        prefs.edit().putInt(KEY_USER_ID, userId).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_USER_ID = "userId"
    }
}
package com.example.concertx

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    val isLoggedIn get() = prefs.contains("userId") || prefs.contains("user_id")

    fun start(userId: Int){
        prefs.edit().putInt("user_id", userId).apply()
    }

    fun saveSession(userId: Int) {
        prefs.edit()
            .putInt("userId", userId)
            .apply()
    }

    fun clear(){
        prefs.edit().clear().apply()
    }
}

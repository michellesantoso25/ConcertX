package com.example.concertx

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.BufferedReader
import java.io.InputStreamReader

class DatabaseHelper(private val context: Context) :
    SQLiteOpenHelper(context, "ConcertX.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        executeSqlFromAssets(db, "ConcertX_schema.sql")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    // Helper untuk dipanggil di MainActivity
    fun getDatabase(): SQLiteDatabase {
        return this.writableDatabase
    }

    private fun executeSqlFromAssets(db: SQLiteDatabase, fileName: String) {
        try {
            val inputStream = context.assets.open(fileName)
            val sqlScript = BufferedReader(InputStreamReader(inputStream)).use { it.readText() }

            val queries = sqlScript.split(";")
            for (query in queries) {
                val trimmedQuery = query.trim()
                if (trimmedQuery.isNotEmpty() && !trimmedQuery.startsWith("--")) {
                    db.execSQL(trimmedQuery)
                }
            }
            android.util.Log.d("DB_SUCCESS", "Semua query schema.sql berhasil dijalankan!")
        } catch (e: Exception) {
            android.util.Log.e("DB_ERROR", "Gagal di schema.sql: ${e.message}", e)
            throw e
        }
    }
}
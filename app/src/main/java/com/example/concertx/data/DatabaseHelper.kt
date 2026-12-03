package com.example.concertx.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.PasswordHasher

class DatabaseHelper(private val context: Context) :
    SQLiteOpenHelper(context, "ConcertX.db", null, 1) {

    // dipanggil setiap database dibuka sebagai tempat untuk mengaktifkan foreign key
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        executeSqlFromAssets(db, "ConcertX_schema.sql")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS \"Transaction\"")
        db.execSQL("DROP TABLE IF EXISTS Concerts")
        db.execSQL("DROP TABLE IF EXISTS Users")
        onCreate(db)
    }

    private fun executeSqlFromAssets(db: SQLiteDatabase, fileName: String) {
        val script = context.assets.open(fileName).bufferedReader().use { it.readText() }

        // Buang baris komentar dan PRAGMA, lalu pecah per statement
        val cleaned = script.lines()
            .filterNot { it.trim().startsWith("--") ||
                    it.trim().startsWith("PRAGMA", ignoreCase = true) }
            .joinToString("\n")

        cleaned.split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { db.execSQL(it) }
    }
}

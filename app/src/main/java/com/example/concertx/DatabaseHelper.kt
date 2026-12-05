package com.example.concertx

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.data.User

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

    // REGISTER: Return rowId user baru, atau -1 kalau gagal (misalnya username sudah ada)
    fun insertUser(username: String, password: String, email: String, phone: String): Long {
        val values = ContentValues().apply {
            put("Username", username)
            put("Password", PasswordHasher.hash(password))
            put("Email", email)
            put("PhoneNumber", phone)
        }
        return writableDatabase.insert("Users", null, values)
    }

    fun isUsernameTaken(username: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ?",
            arrayOf(username)
        ).use { return it.moveToFirst() }
    }

    // LOGIN: Return User kalau username dan password cocok, null kalau tidak
    fun login(username: String, password: String): User? {
        readableDatabase.rawQuery(
            "SELECT UserID, Username, Email, PhoneNumber, Password FROM Users WHERE Username = ?",
            arrayOf(username)
        ).use { c ->
            // Password di database berupa hash, jadi dicek di sini, bukan di query
            return if (c.moveToFirst() && PasswordHasher.verify(password, c.getString(4)))
                User(
                    userId = c.getInt(0),
                    username = c.getString(1),
                    email = c.getString(2),
                    phoneNumber = c.getString(3),
                    password = c.getString(4)
                )
            else null
        }
    }

    // OTP: ambil phonenumber dari database untuk mengirim otp
    fun getPhone(userId: Int): String {
        val cursor = readableDatabase.rawQuery(
            "SELECT PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(userId.toString())
        )
        return cursor.use { if (it.moveToFirst()) it.getString(0) else "" }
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
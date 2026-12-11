package com.example.concertx

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.data.User
import com.example.concertx.data.Concert
import com.example.concertx.data.Transaction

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

    fun getUser(userId: Int): User? = readableDatabase.rawQuery(
        "SELECT UserID, Username, Email, PhoneNumber, Password FROM Users WHERE UserID = ?",
        arrayOf(userId.toString())
    ).use { c -> if (c.moveToFirst()) User(c.getInt(0), c.getString(2), c.getString(1), c.getString(3), c.getString(4)) else null }

    fun saveConcerts(concerts: List<Concert>) {
        writableDatabase.beginTransaction()
        try {
            concerts.forEach { concert ->
                val values = ContentValues().apply {
                    put("ConcertID", concert.concertId); put("Title", concert.title); put("Artist", concert.artist)
                    put("Venue", concert.venue); put("City", concert.city); put("Latitude", concert.latitude)
                    put("Longitude", concert.longitude); put("Date", concert.date); put("Price", concert.price)
                    put("Image", concert.image); put("Description", concert.description); put("Stock", concert.stock)
                }
                writableDatabase.insertWithOnConflict("Concerts", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                val metadata = ContentValues(values).apply { remove("Stock") }
                writableDatabase.update("Concerts", metadata, "ConcertID = ?", arrayOf(concert.concertId.toString()))
            }
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    fun getConcerts(keyword: String = ""): List<Concert> {
        val result = mutableListOf<Concert>()
        val query = "SELECT ConcertID, Title, Artist, Venue, City, Latitude, Longitude, Date, Price, Image, Description, Stock FROM Concerts WHERE (Title LIKE ? OR Artist LIKE ? OR City LIKE ?) ORDER BY Date"
        val term = "%$keyword%"
        readableDatabase.rawQuery(query, arrayOf(term, term, term)).use { c ->
            while (c.moveToNext()) result += Concert(c.getInt(0), c.getString(1), c.getString(2) ?: "", c.getString(3), c.getString(4), c.getDouble(5), c.getDouble(6), c.getString(7), c.getInt(8), c.getString(9) ?: "", c.getString(10) ?: "", c.getInt(11))
        }
        return result
    }

    fun getConcertById(concertId: Int): Concert? = readableDatabase.rawQuery(
        "SELECT ConcertID, Title, Artist, Venue, City, Latitude, Longitude, Date, Price, Image, Description, Stock FROM Concerts WHERE ConcertID = ?",
        arrayOf(concertId.toString())
    ).use { c ->
        if (!c.moveToFirst()) null else Concert(
            c.getInt(0), c.getString(1), c.getString(2) ?: "", c.getString(3), c.getString(4),
            c.getDouble(5), c.getDouble(6), c.getString(7), c.getInt(8), c.getString(9) ?: "",
            c.getString(10) ?: "", c.getInt(11)
        )
    }

    fun getTransactions(userId: Int): List<Pair<Transaction, Concert>> {
        val result = mutableListOf<Pair<Transaction, Concert>>()
        readableDatabase.rawQuery("SELECT t.TransactionID,t.UserId,t.ConcertId,t.Quantity,c.ConcertID,c.Title,c.Artist,c.Venue,c.City,c.Latitude,c.Longitude,c.Date,c.Price,c.Image,c.Description,c.Stock FROM \"Transaction\" t JOIN Concerts c ON c.ConcertID=t.ConcertId WHERE t.UserId=? ORDER BY t.TransactionID DESC", arrayOf(userId.toString())).use { c ->
            while(c.moveToNext()) result += Transaction(c.getInt(0),c.getInt(1),c.getInt(2),c.getInt(3)) to Concert(c.getInt(4),c.getString(5),c.getString(6) ?: "",c.getString(7),c.getString(8),c.getDouble(9),c.getDouble(10),c.getString(11),c.getInt(12),c.getString(13) ?: "",c.getString(14) ?: "",c.getInt(15))
        }
        return result
    }

    // Ambil (ConcertId, Quantity) lama dari sebuah transaksi, null kalau tidak ada
    private fun getTransactionInfo(db: SQLiteDatabase, transactionId: Int): Pair<Int, Int>? =
        db.rawQuery(
            "SELECT ConcertId, Quantity FROM \"Transaction\" WHERE TransactionID = ?",
            arrayOf(transactionId.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) to c.getInt(1) else null }

    // UPDATE: stok disesuaikan dengan selisih jumlah lama dan baru.
    // Return false kalau stok tidak cukup untuk menambah jumlah tiket.
    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val (concertId, oldQuantity) = getTransactionInfo(db, transactionId) ?: return false
            val diff = newQuantity - oldQuantity // positif = tambah tiket, negatif = kurangi tiket

            // Stock - diff: kalau diff positif stok berkurang, kalau negatif stok bertambah.
            // Syarat Stock >= diff memastikan stok tidak pernah minus.
            val stockUpdate = db.compileStatement(
                "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?"
            )
            stockUpdate.bindLong(1, diff.toLong())
            stockUpdate.bindLong(2, concertId.toLong())
            stockUpdate.bindLong(3, diff.toLong())
            if (stockUpdate.executeUpdateDelete() == 0) return false

            val values = ContentValues().apply { put("Quantity", newQuantity) }
            db.update("\"Transaction\"", values, "TransactionID = ?", arrayOf(transactionId.toString()))
            db.setTransactionSuccessful()
            true
        } finally { db.endTransaction() }
    }

    // DELETE: tiket dikembalikan ke stok konser sebelum transaksi dihapus
    fun deleteTransaction(transactionId: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val (concertId, quantity) = getTransactionInfo(db, transactionId) ?: return false
            db.execSQL(
                "UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?",
                arrayOf(quantity, concertId)
            )
            db.delete("\"Transaction\"", "TransactionID = ?", arrayOf(transactionId.toString()))
            db.setTransactionSuccessful()
            true
        } finally { db.endTransaction() }
    }

    fun purchaseTickets(userId: Int, concertId: Int, quantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val stockUpdate = db.compileStatement("UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?")
            stockUpdate.bindLong(1, quantity.toLong())
            stockUpdate.bindLong(2, concertId.toLong())
            stockUpdate.bindLong(3, quantity.toLong())
            if (stockUpdate.executeUpdateDelete() == 0) return false
            val values = ContentValues().apply { put("UserId", userId); put("ConcertId", concertId); put("Quantity", quantity) }
            if (db.insert("\"Transaction\"", null, values) == -1L) return false
            db.setTransactionSuccessful()
            true
        } finally { db.endTransaction() }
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

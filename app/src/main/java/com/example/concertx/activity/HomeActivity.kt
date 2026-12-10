package com.example.concertx.activity

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.SessionManager
import com.example.concertx.data.Concert
import com.example.concertx.data.User
import com.example.concertx.service.ConcertAdapter
import com.example.concertx.service.TransactionAdapter
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.json.JSONArray

class HomeActivity : AppCompatActivity() {
    private lateinit var db: DatabaseHelper
    private var userId = -1
    private var user: User? = null
    private var concertAdapter: ConcertAdapter? = null
    private lateinit var content: android.widget.FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.navbar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            insets
        }
        db = DatabaseHelper(this)
        userId = SessionManager(this).userId
        user = db.getUser(userId)
        if (user == null) { // session tidak valid -> kembali ke Login
            SessionManager(this).clear()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        content = findViewById(R.id.homeContent)
        val navigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        navigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showHome()
                R.id.nav_transactions -> showTransactions()
                R.id.nav_profile -> showProfile()
            }
            true
        }
        navigation.selectedItemId = R.id.nav_home
        fetchConcerts()
    }

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized && concertAdapter != null) updateConcertEmptyState()
    }

    private fun showHome() {
        val view = layoutInflater.inflate(R.layout.activity_home, content, false)
        content.removeAllViews(); content.addView(view)
        val list = view.findViewById<RecyclerView>(R.id.rvConcerts)
        list.layoutManager = LinearLayoutManager(this)
        concertAdapter = ConcertAdapter(db.getConcerts()) { concert ->
            startActivity(
                ConcertDetailActivity.createIntent(
                    this,
                    concert
                )
            )
        }
        list.adapter = concertAdapter
        updateConcertEmptyState(view)
        view.findViewById<ImageButton>(R.id.btnSearch).setOnClickListener { startActivity(Intent(this, SearchActivity::class.java)) }
    }

    private fun updateConcertEmptyState(view: View? = content.getChildAt(0)) {
        view ?: return
        val concerts = db.getConcerts()
        view.findViewById<TextView>(R.id.tvConcertCount)?.text = getString(R.string.concerts_count, concerts.size)
        view.findViewById<TextView>(R.id.tvConcertEmpty)?.visibility = if (concerts.isEmpty()) View.VISIBLE else View.GONE
        concertAdapter?.replaceItems(concerts)
    }

    private fun fetchConcerts() {
        val url = "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
        val request = JsonArrayRequest(Request.Method.GET, url, null, { payload ->
            val items = parseConcerts(payload)
            db.saveConcerts(items)
            updateConcertEmptyState()
        }, {
            // Tampilkan cache lokal ketika koneksi/API tidak tersedia.
            updateConcertEmptyState()
        })
        Volley.newRequestQueue(applicationContext).add(request)
    }

    private fun parseConcerts(array: JSONArray): List<Concert> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            fun text(vararg keys: String): String {
                keys.forEach { key -> if (!item.isNull(key)) return item.optString(key, "") }
                return ""
            }
            fun number(vararg keys: String): Double {
                keys.forEach { key -> if (!item.isNull(key)) return item.optDouble(key, 0.0) }
                return 0.0
            }
            val city = text("City", "city")
            val knownVenue = when (city.lowercase()) {
                "jakarta" -> -6.2153 to 106.8036
                "jogjakarta", "yogyakarta" -> -7.7956 to 110.3865
                "surabaya" -> -7.2575 to 112.7521
                else -> 0.0 to 0.0
            }
            val latitude = number("Latitude", "latitude", "lat").takeIf { it != 0.0 } ?: knownVenue.first
            val longitude = number("Longitude", "longitude", "lng").takeIf { it != 0.0 } ?: knownVenue.second
            add(Concert(
                number("ConcertID", "concertId", "id").toInt(), text("Title", "title", "name"),
                text("Artist", "artist"), text("Venue", "venue"), city,
                latitude, longitude,
                text("Date", "date"), number("Price", "price").toInt(), text("Image", "image", "poster", "Poster"),
                text("Description", "description"), number("Stock", "stock", "availableStock").toInt()
            ))
        }
    }

    private fun showTransactions() {
        val root = sectionRoot(R.string.transaction_title)
        val rows = db.getTransactions(userId)
        if (rows.isEmpty()) {
            root.addView(label(getString(R.string.transactions_empty), 16, R.color.cx_text_secondary).apply { gravity = Gravity.CENTER; setPadding(24, 48, 24, 0) })
            return
        }
        val list = RecyclerView(this).apply { layoutManager = LinearLayoutManager(this@HomeActivity); isNestedScrollingEnabled = false }
        list.adapter = TransactionAdapter(rows, { transaction, value, field ->
            val amount = value.toIntOrNull()
            when {
                value.isBlank() -> field.error = getString(R.string.error_quantity_required)
                amount == null || amount <= 0 -> field.error = getString(R.string.error_quantity_invalid)
                else -> {
                    db.updateTransactionQuantity(transaction.transactionId, amount)
                    Toast.makeText(this, R.string.transaction_updated, Toast.LENGTH_SHORT).show()
                    showTransactions()
                }
            }
        }, { transaction ->
            AlertDialog.Builder(this).setMessage(R.string.confirm_delete_ticket)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ -> db.deleteTransaction(transaction.transactionId); showTransactions() }
                .show()
        })
        root.addView(list, LinearLayout.LayoutParams(-1, -2))
    }


    private fun showProfile() {
        val view = layoutInflater.inflate(
            R.layout.activity_profile,
            content,
            false
        )

        content.removeAllViews()
        content.addView(view)

        val currentUser = user ?: db.getUser(userId)

        val avatar = view.findViewById<TextView>(R.id.tvAvatar)
        val username = view.findViewById<TextView>(R.id.tvUsername)
        val email = view.findViewById<TextView>(R.id.tvEmail)
        val phone = view.findViewById<TextView>(R.id.tvPhone)
        val accountButton = view.findViewById<Button>(R.id.btnAccount)

        if (currentUser == null) {
            // Guest user
            avatar.text = "G"
            username.text = "Guest"
            email.text = "Not signed in"
            phone.text = "Not signed in"

            accountButton.text = "Log out"

            accountButton.setOnClickListener {
                startActivity(Intent(this, LoginActivity::class.java))
            }

        } else {
            // Registered user
            avatar.text = currentUser.username
                .firstOrNull()?.uppercase() ?: "U"

            username.text = currentUser.username
            email.text = currentUser.email
            phone.text = currentUser.phoneNumber

            accountButton.text = getString(R.string.logout)

            accountButton.setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle(R.string.logout_confirm_title)
                    .setMessage(R.string.confirm_logout)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.logout) { _, _ ->
                        SessionManager(this).clear()
                        // Navigate to Login Page
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
                    .show()
            }
        }
    }


    private fun sectionRoot(title: Int): LinearLayout {
        content.removeAllViews()
        val scroll = android.widget.ScrollView(this)
        content.addView(scroll)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(20)) }
        scroll.addView(root)
        root.addView(label(getString(title), 28, R.color.cx_text_primary, true).apply { setPadding(0, 0, 0, dp(24)) })
        return root
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(getColor(color));
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

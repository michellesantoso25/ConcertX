package com.example.concertx.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.service.ConcertAdapter
import com.example.concertx.setScreen

class SearchActivity : AppCompatActivity() {
    private lateinit var database: DatabaseHelper
    private lateinit var adapter: ConcertAdapter
    private lateinit var empty: TextView
    private lateinit var queryField: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_search)

        database = DatabaseHelper(this)
        queryField = findViewById(R.id.etSearch)
        empty = findViewById(R.id.tvSearchEmpty)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        // Data diambil dari cache SQLite, TIDAK memanggil API lagi
        adapter = ConcertAdapter(database.getConcerts()) { concert ->
            startActivity(ConcertDetailActivity.createIntent(this, concert))
        }
        findViewById<RecyclerView>(R.id.rvSearchResults).apply {
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = this@SearchActivity.adapter
        }

        // Filter setiap kali user mengetik
        queryField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) =
                updateResults(s?.toString().orEmpty())
            override fun afterTextChanged(s: Editable?) = Unit
        })
        updateResults("")
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) updateResults(queryField.text.toString())
    }

    // LIKE di SQLite sudah case-insensitive dan "%kata%" = partial match
    private fun updateResults(term: String) {
        val results = database.getConcerts(term.trim())
        adapter.replaceItems(results)
        empty.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
    }
}
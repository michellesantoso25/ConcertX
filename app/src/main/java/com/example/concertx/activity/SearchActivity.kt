package com.example.concertx.activity

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.service.ConcertAdapter

class SearchActivity : AppCompatActivity() {
    private lateinit var database: DatabaseHelper
    private lateinit var adapter: ConcertAdapter
    private lateinit var empty: TextView
    private lateinit var queryField: EditText
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = DatabaseHelper(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(28), dp(20), dp(12)); setBackgroundColor(getColor(R.color.cx_background)) }
        setContentView(root)
        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        topBar.addView(android.widget.ImageButton(this).apply {
            contentDescription = getString(R.string.back); setImageResource(R.drawable.ic_arrow_back); imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.cx_text_primary)); setBackgroundResource(R.drawable.bg_icon_circle); setPadding(dp(10), dp(10), dp(10), dp(10)); setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        topBar.addView(TextView(this).apply { text = getString(R.string.search_title); textSize = 25f; setTextColor(getColor(R.color.cx_text_primary)); setTypeface(typeface, android.graphics.Typeface.BOLD) }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(14) })
        root.addView(topBar)
        queryField = EditText(this).apply { hint = getString(R.string.search_hint); setTextColor(getColor(R.color.cx_text_primary)); setHintTextColor(getColor(R.color.cx_text_muted)); setSingleLine(true) }
        root.addView(queryField, LinearLayout.LayoutParams(-1, dp(56)))
        empty = TextView(this).apply { text = getString(R.string.search_empty); textSize = 15f; setTextColor(getColor(R.color.cx_text_secondary)); gravity = android.view.Gravity.CENTER; visibility = View.GONE }
        root.addView(empty, LinearLayout.LayoutParams(-1, dp(54)))
        val list = RecyclerView(this).apply { layoutManager = LinearLayoutManager(this@SearchActivity) }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        adapter = ConcertAdapter(database.getConcerts()) { concert ->
            startActivity(
                ConcertDetailActivity.createIntent(
                    this,
                    concert
                )
            )
        }
        list.adapter = adapter
        updateResults("")
        queryField.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = updateResults(s?.toString().orEmpty())
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
    }
    override fun onResume() {
        super.onResume()
        if (::queryField.isInitialized && ::adapter.isInitialized) updateResults(queryField.text.toString())
    }
    private fun updateResults(term: String) {
        val results = database.getConcerts(term.trim())
        adapter.replaceItems(results)
        empty.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

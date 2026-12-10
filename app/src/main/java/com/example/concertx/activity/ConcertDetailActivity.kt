package com.example.concertx.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.DatabaseHelper
import com.example.concertx.R
import com.example.concertx.data.Concert
import com.example.concertx.service.loadPoster
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.MapStyleOptions
import java.text.NumberFormat
import java.util.Locale

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var concert: Concert
    private lateinit var mapView: MapView
    private lateinit var quantity: EditText
    private lateinit var buyButton: com.google.android.material.button.MaterialButton
    private lateinit var database: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = DatabaseHelper(this)
        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        concert = database.getConcertById(concertId) ?: run { finish(); return }
        setContentView(R.layout.activity_concert_detail)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) {
            view, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
        }
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        loadPoster(findViewById(R.id.ivDetailPoster), concert.image)
        findViewById<TextView>(R.id.tvDetailArtist).text = concert.artist.ifBlank { getString(R.string.detail_artist_label) }
        findViewById<TextView>(R.id.tvDetailTitle).text = concert.title
        findViewById<TextView>(R.id.tvDetailVenue).text = getString(R.string.detail_venue_format, concert.venue, concert.city)
        findViewById<TextView>(R.id.tvDetailDate).text = concert.date
        findViewById<TextView>(R.id.tvDetailPrice).text = getString(R.string.detail_price_format, NumberFormat.getNumberInstance(Locale.Builder().setLanguage("id").setRegion("ID").build()).format(concert.price))
        findViewById<TextView>(R.id.tvDetailStock).text = getString(R.string.stock_available, concert.stock)
        findViewById<TextView>(R.id.tvDetailDescription).text = concert.description

        mapView = findViewById(R.id.venueMap)
        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this)

        quantity = findViewById(R.id.etTicketQuantity)
        buyButton = findViewById(R.id.btnBuyTicket)

        quantity.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s?.toString()?.toIntOrNull()
                buyButton.isEnabled = value != null && value > 0
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        buyButton.setOnClickListener { buyTickets() }
    }

    override fun onMapReady(map: com.google.android.gms.maps.GoogleMap) {
        val venue = LatLng(concert.latitude, concert.longitude)
        map.addMarker(MarkerOptions().position(venue).title(concert.venue))
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(venue, 14f))
        map.uiSettings.isMapToolbarEnabled = true
        runCatching { map.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.concertx_map_style)) }
    }

    private fun buyTickets() {
        val amount = quantity.text.toString().toIntOrNull()
        if (amount == null || amount <= 0) {
            toast(R.string.error_quantity_invalid)
            return
        }
        if (amount > concert.stock) {
            toast(R.string.error_quantity_exceeds_stock)
            return
        }
        val userId = com.example.concertx.SessionManager(this).userId
        if (userId < 0) { toast(R.string.error_user_not_found); finish(); return }
        if (!database.purchaseTickets(userId, concert.concertId, amount)) {
            Toast.makeText(this, R.string.error_purchase_failed, Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, R.string.purchase_success, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onStart() {
        super.onStart()
        if (::mapView.isInitialized) mapView.onStart()
    }
    override fun onResume() {
        super.onResume();
        if (::mapView.isInitialized) mapView.onResume()
    }
    override fun onPause() {
        if (::mapView.isInitialized) mapView.onPause();
        super.onPause()
    }
    override fun onDestroy() {
        if (::mapView.isInitialized) mapView.onDestroy();
        super.onDestroy()
    }
    override fun onLowMemory() {
        super.onLowMemory();
        if (::mapView.isInitialized) mapView.onLowMemory() }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private const val EXTRA_CONCERT_ID = "concert_id"
        fun createIntent(context: Context, concert: Concert) = Intent(context, ConcertDetailActivity::class.java).apply {
            putExtra(EXTRA_CONCERT_ID, concert.concertId)
        }
    }
}

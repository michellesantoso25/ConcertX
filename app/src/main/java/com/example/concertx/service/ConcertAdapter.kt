package com.example.concertx.service

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.Concert

class ConcertAdapter(private var concerts: List<Concert>, private val onConcertClick: (Concert) -> Unit = {}) : RecyclerView.Adapter<ConcertAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val poster: ImageView = view.findViewById(R.id.ivConcertPoster)
        val title: TextView = view.findViewById(R.id.tvConcertTitle)
        val venue: TextView = view.findViewById(R.id.tvConcertVenue)
        val city: TextView = view.findViewById(R.id.tvConcertCity)
        val date: TextView = view.findViewById(R.id.tvConcertDate)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(
            R.layout.item_concert, parent, false))
    override fun getItemCount() = concerts.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val concert = concerts[position]
        holder.title.text = concert.title
        holder.venue.text = concert.venue
        holder.city.text = concert.city
        holder.date.text = concert.date
        loadPoster(holder.poster, concert.image)
        holder.itemView.setOnClickListener { onConcertClick(concert) }
    }
    fun replaceItems(items: List<Concert>) { concerts = items; notifyDataSetChanged() }
}
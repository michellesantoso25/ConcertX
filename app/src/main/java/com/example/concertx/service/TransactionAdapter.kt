package com.example.concertx.service

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.Concert
import com.example.concertx.data.Transaction

class TransactionAdapter(
    private val rows: List<Pair<Transaction, Concert>>,
    private val update: (Transaction, String, EditText) -> Unit,
    private val delete: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val poster: ImageView = view.findViewById(R.id.ivTransactionPoster)
        val title: TextView = view.findViewById(R.id.tvTransactionTitle)
        val venue: TextView = view.findViewById(R.id.tvTransactionVenue)
        val date: TextView = view.findViewById(R.id.tvTransactionDate)
        val quantity: EditText = view.findViewById(R.id.etTransactionQuantity)
        val updateButton: View = view.findViewById(R.id.btnUpdateTransaction)
        val deleteButton: View = view.findViewById(R.id.btnDeleteTransaction)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(
            R.layout.item_transaction, parent, false))
    override fun getItemCount() = rows.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val (transaction, concert) = rows[position]
        holder.title.text = concert.title
        holder.venue.text = concert.venue
        holder.date.text = concert.date
        holder.quantity.setText(transaction.quantity.toString())
        loadPoster(holder.poster, concert.image)
        holder.updateButton.setOnClickListener { update(transaction, holder.quantity.text.toString(), holder.quantity) }
        holder.deleteButton.setOnClickListener { delete(transaction) }
    }
}
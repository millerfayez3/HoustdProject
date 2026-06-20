package com.houstd.app.ui.student

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.BookingRequest
import com.houstd.app.data.model.RequestStatus

class TransactionAdapter(
    private val transactions: List<BookingRequest>,
    private val onPayClick: (BookingRequest) -> Unit,
    private val onRateClick: (BookingRequest) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvUnitName: TextView = view.findViewById(R.id.tvUnitName)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val btnPayNow: Button = view.findViewById(R.id.btnPayNow)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = transactions[position]
        holder.tvUnitName.text = item.property.name
        holder.tvAmount.text = "Amount: $${item.totalPayment}"
        holder.tvStatus.text = "Status: ${item.status.name}"

        if (item.status == RequestStatus.PENDING) {
            holder.btnPayNow.visibility = View.VISIBLE
            holder.btnPayNow.text = "Pay Now"
            holder.btnPayNow.setOnClickListener { onPayClick(item) }
        } else if (item.status == RequestStatus.APPROVED) {
            holder.btnPayNow.visibility = View.VISIBLE
            holder.btnPayNow.text = "Rate Unit"
            holder.btnPayNow.setOnClickListener { onRateClick(item) }
        } else {
            holder.btnPayNow.visibility = View.GONE
        }
    }

    override fun getItemCount() = transactions.size
}

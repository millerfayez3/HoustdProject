package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.BookingRequest
import com.houstd.app.databinding.ItemPropertyListBinding
import com.houstd.app.ui.common.loadPropertyThumb

class RequestAdapter(
    private var items: List<BookingRequest>,
    private val onClick: (BookingRequest) -> Unit
) : RecyclerView.Adapter<RequestAdapter.VH>() {

    inner class VH(private val b: ItemPropertyListBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(req: BookingRequest) {
            b.tvPropertyName.text = req.property.name
            b.tvLocation.text     = req.property.location
            b.tvRating.text       = req.property.rating.toString()
            b.tvPrice.text        = "EGP ${req.property.price.toInt()}/month"
            b.tvTypeBadge.text    = req.property.type
            b.ivPropertyImage.loadPropertyThumb(req.property, R.drawable.placeholder_property)
            b.requesterRow.visibility = android.view.View.VISIBLE
            b.tvRequester.text    = req.student.name
            b.btnArrow.setOnClickListener { onClick(req) }
            b.root.setOnClickListener { onClick(req) }

            if (req.status == com.houstd.app.data.model.RequestStatus.REJECTED) {
                b.tvRejectedBadge.visibility = android.view.View.VISIBLE
                b.btnArrow.visibility = android.view.View.GONE
            } else {
                b.tvRejectedBadge.visibility = android.view.View.GONE
                b.btnArrow.visibility = android.view.View.VISIBLE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemPropertyListBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun updateData(newItems: List<BookingRequest>) {
        items = newItems
        notifyDataSetChanged()
    }
}

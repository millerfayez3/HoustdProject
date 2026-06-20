package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.data.model.Property
import com.houstd.app.databinding.ItemAdminScanBinding

class AdminScanAdapter(
    private var items: List<Property>,
    private val onApprove: (Property) -> Unit,
    private val onReject: (Property) -> Unit,
    private val onOpen: (Property) -> Unit
) : RecyclerView.Adapter<AdminScanAdapter.VH>() {

    inner class VH(private val b: ItemAdminScanBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(property: Property) {
            b.tvPropertyName.text = property.name
            b.tvOwner.text = "Owner: ${property.ownerName.takeIf { it.isNotBlank() } ?: property.ownerId}"
            b.tvStatus.text = if (property.isVisible) "Approved" else "Pending review"
            b.btnApprove.setOnClickListener { onApprove(property) }
            b.btnReject.setOnClickListener { onReject(property) }
            b.root.setOnClickListener { onOpen(property) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemAdminScanBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun updateData(newItems: List<Property>) {
        items = newItems
        notifyDataSetChanged()
    }
}

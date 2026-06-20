package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.databinding.ItemPropertyListBinding
import com.houstd.app.ui.common.loadPropertyThumb

class PropertyListAdapter(
    private var items: List<Property>,
    private val onClick: (Property) -> Unit
) : RecyclerView.Adapter<PropertyListAdapter.VH>() {

    inner class VH(private val b: ItemPropertyListBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(property: Property) {
            b.tvPropertyName.text = property.name
            b.tvLocation.text     = property.location
            b.tvPrice.text        = "EGP ${property.price.toInt()}/month"
            b.tvRating.text       = property.rating.toString()
            b.tvTypeBadge.text    = property.type
            
            b.ivPropertyImage.loadPropertyThumb(property, R.drawable.placeholder_property)
            
            b.root.setOnClickListener { onClick(property) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemPropertyListBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun updateData(newList: List<Property>) {
        items = newList
        notifyDataSetChanged()
    }
}

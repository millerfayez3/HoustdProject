package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.databinding.ItemPropertyGridBinding
import com.houstd.app.ui.common.loadPropertyThumb

class PropertyGridAdapter(
    private var items: List<Property>,
    private val onFavoriteClick: ((Property) -> Unit)? = null,
    private val onClick: (Property) -> Unit
) : RecyclerView.Adapter<PropertyGridAdapter.VH>() {

    inner class VH(private val b: ItemPropertyGridBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(property: Property) {
            b.tvPropertyName.text = property.name
            b.tvLocation.text     = property.location
            b.tvRating.text       = property.rating.toString()
            b.tvPrice.text        = "EGP ${property.price.toInt()}/month"
            b.ivPropertyImage.loadPropertyThumb(property, R.drawable.placeholder_property)
            
            b.ivFavorite.setImageResource(if (property.isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_white)
            if (property.isFavorite) {
                b.ivFavorite.setColorFilter(androidx.core.content.ContextCompat.getColor(b.root.context, android.R.color.holo_red_dark), android.graphics.PorterDuff.Mode.SRC_IN)
            } else {
                b.ivFavorite.clearColorFilter()
            }
            
            b.btnFavorite.setOnClickListener {
                onFavoriteClick?.invoke(property)
            }
            
            b.root.setOnClickListener { onClick(property) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemPropertyGridBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun updateData(newList: List<Property>) {
        items = newList
        notifyDataSetChanged()
    }
}

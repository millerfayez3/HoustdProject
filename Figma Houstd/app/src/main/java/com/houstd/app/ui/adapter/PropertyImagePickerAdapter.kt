package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.ui.common.loadLocalImage

class PropertyImagePickerAdapter(
    private var images: List<String>,
    private var selectedIndex: Int,
    private val onImageSelected: (Int) -> Unit
) : RecyclerView.Adapter<PropertyImagePickerAdapter.ViewHolder>() {

    fun updateData(newImages: List<String>, newIndex: Int) {
        images = newImages
        selectedIndex = newIndex
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_image_picker, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val uri = images[position]
        holder.ivImage.loadLocalImage(uri, R.drawable.placeholder_property)
        holder.overlay.visibility = if (position == selectedIndex) View.VISIBLE else View.GONE
        
        holder.itemView.setOnClickListener {
            onImageSelected(position)
        }
    }

    override fun getItemCount() = images.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivImage)
        val overlay: View = view.findViewById(R.id.selectedOverlay)
    }
}

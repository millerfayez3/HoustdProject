package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.AppActivity

class AdminActivityAdapter(
    private val activities: List<AppActivity>
) : RecyclerView.Adapter<AdminActivityAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_activity, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val activity = activities[position]
        holder.tvAction.text = activity.title
        holder.tvDetails.text = activity.description
        
        val date = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(activity.timestamp))
        holder.tvMeta.text = date
    }

    override fun getItemCount() = activities.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAction: TextView = view.findViewById(R.id.tvAction)
        val tvDetails: TextView = view.findViewById(R.id.tvDetails)
        val tvMeta: TextView = view.findViewById(R.id.tvMeta)
    }
}

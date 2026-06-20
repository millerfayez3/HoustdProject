package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.data.model.Notification
import com.houstd.app.databinding.ItemNotificationBinding
import android.view.View

class NotificationAdapter(
    private val items: MutableList<Notification>,
    private val onNotificationClick: (Notification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.VH>() {

    inner class VH(private val b: ItemNotificationBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(notif: Notification) {
            b.tvNotifTitle.text   = notif.title
            b.tvNotifMessage.text = notif.message
            b.tvTime.text         = notif.time
            b.unreadDot.visibility = if (notif.isRead) View.GONE else View.VISIBLE
            
            b.root.setOnClickListener {
                onNotificationClick(notif)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun markAllRead() {
        items.replaceAll { it.copy(isRead = true) }
        notifyDataSetChanged()
    }
}

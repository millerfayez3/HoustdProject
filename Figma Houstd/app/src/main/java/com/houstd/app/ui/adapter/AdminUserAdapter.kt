package com.houstd.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.data.model.User
import com.houstd.app.databinding.ItemUserAdminBinding
import com.houstd.app.ui.common.loadNetworkImage

class AdminUserAdapter(
    private var items: List<User>,
    private val onClick: (User) -> Unit,
    private val onChat: (User) -> Unit,
    private val onDelete: (User) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.VH>() {

    inner class VH(private val b: ItemUserAdminBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(user: User) {
            b.tvUserName.text = user.name
            b.tvUserEmail.text = user.email
            b.tvRoleBadge.text = user.role.name.lowercase().replaceFirstChar { it.uppercase() }
            b.vBlockedDot.visibility = if (user.isBlocked) android.view.View.VISIBLE else android.view.View.GONE
            user.photoUrl?.let {
                b.ivAvatar.loadNetworkImage(it, com.houstd.app.R.drawable.placeholder_avatar)
            }
            b.root.setOnClickListener { onClick(user) }
            b.btnChatUser.setOnClickListener { onChat(user) }
            b.btnBlockUser.setOnClickListener { onDelete(user) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemUserAdminBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
    override fun getItemCount() = items.size

    fun updateData(newItems: List<User>) {
        items = newItems
        notifyDataSetChanged()
    }
}

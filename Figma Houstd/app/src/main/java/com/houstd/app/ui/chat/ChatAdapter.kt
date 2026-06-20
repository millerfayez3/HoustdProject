package com.houstd.app.ui.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R

class ChatAdapter(
    private val messages: MutableList<ChatMessage>,
    private val currentSenderId: String   // "student", "owner", "admin"
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_SENT     = 0
        private const val VIEW_RECEIVED = 1
        private const val VIEW_SYSTEM   = 2
    }

    override fun getItemViewType(position: Int): Int {
        val msg = messages[position]
        return when {
            msg.type == MessageType.SYSTEM       -> VIEW_SYSTEM
            msg.senderId == currentSenderId      -> VIEW_SENT
            else                                 -> VIEW_RECEIVED
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_SENT     -> SentHolder(inflater.inflate(R.layout.item_chat_sent,     parent, false))
            VIEW_RECEIVED -> RecvHolder(inflater.inflate(R.layout.item_chat_received, parent, false))
            else          -> SysHolder (inflater.inflate(R.layout.item_chat_system,   parent, false))
        }
    }

    override fun getItemCount() = messages.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position]
        when (holder) {
            is SentHolder -> {
                holder.tvMessage.text   = msg.text
                holder.tvTime.text      = msg.timestamp
            }
            is RecvHolder -> {
                holder.tvSender.text    = msg.senderName
                holder.tvMessage.text   = msg.text
                holder.tvTime.text      = msg.timestamp
            }
            is SysHolder  -> {
                holder.tvSystem.text    = msg.text
            }
        }
    }

    fun addMessage(msg: ChatMessage) {
        messages.add(msg)
        notifyItemInserted(messages.size - 1)
    }

    // ── ViewHolders ──────────────────────────────────────────────────────────
    class SentHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvMessage: TextView = v.findViewById(R.id.tvMessageSent)
        val tvTime:    TextView = v.findViewById(R.id.tvTimeSent)
    }
    class RecvHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvSender:  TextView = v.findViewById(R.id.tvSenderName)
        val tvMessage: TextView = v.findViewById(R.id.tvMessageReceived)
        val tvTime:    TextView = v.findViewById(R.id.tvTimeReceived)
    }
    class SysHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvSystem:  TextView = v.findViewById(R.id.tvSystemMessage)
    }
}

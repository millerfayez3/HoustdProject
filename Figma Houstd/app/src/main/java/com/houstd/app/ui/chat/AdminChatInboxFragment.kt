package com.houstd.app.ui.chat

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.remote.dto.ChatThreadDto
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentAdminChatInboxBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AdminChatInboxFragment : Fragment() {

    private var _binding: FragmentAdminChatInboxBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminChatInboxBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvChatThreads.layoutManager = LinearLayoutManager(requireContext())

        // Poll threads every 5 seconds while visible
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    loadThreads()
                    delay(5000)
                }
            }
        }
    }

    private suspend fun loadThreads() {
        val result = HoustdRepository.getChatThreads()
        result.onSuccess { threads ->
            val mapped = threads.map { t ->
                ChatThread(
                    threadId   = t.id,
                    userId     = t.peerId ?: -1,
                    userName   = t.peerName,
                    userRole   = t.peerRole,
                    type       = t.type,
                    lastMessage = "",
                    time       = ""
                )
            }
            binding.rvChatThreads.adapter = ChatThreadAdapter(mapped) { thread ->
                startActivity(Intent(requireContext(), ChatHostActivity::class.java).apply {
                    putExtra("CHAT_MODE", thread.type)
                    putExtra("THREAD_ID", thread.threadId)
                    putExtra("CHAT_TITLE", thread.userName)
                    putExtra("CHAT_SUBTITLE", thread.userRole)
                    putExtra("PEER_ID", thread.userId)
                })
            }
        }.onFailure {
            if (isAdded) Toast.makeText(requireContext(), "Failed to load chats", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

// ── Shared Data Model ─────────────────────────────────────────────────────────
data class ChatThread(
    val threadId:    Int,
    val userId:      Int,
    val userName:    String,
    val userRole:    String,
    val type:        String,
    val lastMessage: String,
    val time:        String
)

// ── Shared Adapter ────────────────────────────────────────────────────────────
class ChatThreadAdapter(
    private val threads: List<ChatThread>,
    private val onClick: (ChatThread) -> Unit
) : RecyclerView.Adapter<ChatThreadAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvName:    TextView = v.findViewById(R.id.tvThreadName)
        val tvRole:    TextView = v.findViewById(R.id.tvThreadRole)
        val tvPreview: TextView = v.findViewById(R.id.tvThreadPreview)
        val tvTime:    TextView = v.findViewById(R.id.tvThreadTime)
        val tvBadge:   TextView = v.findViewById(R.id.tvUnreadBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_chat_thread, parent, false))

    override fun getItemCount() = threads.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = threads[position]
        holder.tvName.text = item.userName
        holder.tvRole.text = when (item.type) {
            "bot"     -> "🤖 Bot Chat"
            "support" -> "🎧 Support"
            "direct"  -> "💬 Direct"
            else      -> item.userRole
        }
        holder.tvPreview.text = item.lastMessage.ifBlank { "Tap to open" }
        holder.tvTime.text    = item.time
        holder.tvBadge.visibility = View.GONE
        holder.itemView.setOnClickListener { onClick(item) }
    }
}

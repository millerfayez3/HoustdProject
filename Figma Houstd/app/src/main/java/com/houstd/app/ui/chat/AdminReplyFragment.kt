package com.houstd.app.ui.chat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.databinding.FragmentChatBinding
import java.text.SimpleDateFormat
import java.util.*

/**
 * AdminReplyFragment – opens when admin taps on a thread in the inbox.
 * Allows the admin to read the conversation history and reply.
 */
class AdminReplyFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()

    companion object {
        fun newInstance(adminName: String, peerName: String, peerRole: String, threadId: String) =
            AdminReplyFragment().apply {
                arguments = Bundle().apply {
                    putString("ADMIN_NAME", adminName)
                    putString("PEER_NAME",  peerName)
                    putString("PEER_ROLE",  peerRole)
                    putString("THREAD_ID",  threadId)
                }
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adminName = arguments?.getString("ADMIN_NAME") ?: "Support Team"
        val peerName  = arguments?.getString("PEER_NAME")  ?: "User"
        val peerRole  = arguments?.getString("PEER_ROLE")  ?: "STUDENT"
        val threadId  = arguments?.getString("THREAD_ID")  ?: ""

        binding.tvChatTitle.text    = peerName
        binding.tvChatSubtitle.text = "${if (peerRole == "STUDENT") "Student" else "Owner"} · Chat Thread"

        adapter = ChatAdapter(messages, "admin")
        binding.rvChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.rvChat.adapter = adapter

        // Pre-populate with sample conversation history
        loadSampleHistory(peerName, peerRole)

        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.btnSend.setOnClickListener { sendAdminReply(adminName) }
        binding.etMessage.setOnEditorActionListener { _, _, _ -> sendAdminReply(adminName); true }
    }

    private fun sendAdminReply(adminName: String) {
        val text = binding.etMessage.text.toString().trim()
        if (text.isEmpty()) return
        binding.etMessage.text.clear()

        val msg = ChatMessage(
            id         = UUID.randomUUID().toString(),
            senderId   = "admin",
            senderName = adminName,
            text       = text,
            timestamp  = now()
        )
        adapter.addMessage(msg)
        binding.rvChat.scrollToPosition(messages.size - 1)
    }

    private fun loadSampleHistory(peerName: String, peerRole: String) {
        val role = if (peerRole == "STUDENT") "student" else "owner"
        val sampleMessages = when (peerRole) {
            "STUDENT" -> listOf(
                ChatMessage(uuid(), role, peerName, "Hi, I have a question about booking a property.", "2:30 PM"),
                ChatMessage(uuid(), "bot", "Houstd Bot 🤖", "Hello! 👋 How can I help you?", "2:30 PM"),
                ChatMessage(uuid(), role, peerName, "I want to talk to an agent please.", "2:31 PM"),
                ChatMessage(uuid(), "system", "System", "── Connected to Houstd Support ──", "2:31 PM", MessageType.SYSTEM),
                ChatMessage(uuid(), "admin", "Support Team", "Hello! How can I assist you?", "2:32 PM"),
                ChatMessage(uuid(), role, peerName, "Can I extend my booking period?", "2:33 PM")
            )
            else -> listOf(
                ChatMessage(uuid(), role, peerName, "Hello, I need help with my property listing.", "3:15 PM"),
                ChatMessage(uuid(), "bot", "Houstd Bot 🤖", "Hello! 👋 How can I help you?", "3:15 PM"),
                ChatMessage(uuid(), role, peerName, "Talk to agent", "3:16 PM"),
                ChatMessage(uuid(), "system", "System", "── Connected to Houstd Support ──", "3:16 PM", MessageType.SYSTEM),
                ChatMessage(uuid(), "admin", "Support Team", "Hi! How can I help you with your listing?", "3:17 PM"),
                ChatMessage(uuid(), role, peerName, "My property images aren't showing correctly.", "3:18 PM")
            )
        }
        sampleMessages.forEach { adapter.addMessage(it) }
        if (messages.isNotEmpty()) {
            binding.rvChat.scrollToPosition(messages.size - 1)
        }
    }

    private fun uuid() = UUID.randomUUID().toString()
    private fun now()  = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

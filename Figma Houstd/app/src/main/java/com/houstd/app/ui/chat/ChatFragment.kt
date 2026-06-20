package com.houstd.app.ui.chat

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentChatBinding
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private var myUserId: Int = -1
    private var threadId: Int = -1
    private var chatMode = "bot"
    private var chatTitle = "Houstd Assistant"
    private var chatSubtitle = "Online · Typically replies instantly"
    private var peerId: Int = -1

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: ChatAdapter

    // Single poll job — always cancelled before a new one starts
    private var pollJob: Job? = null
    private var lastMessageCount = -1

    // Guard: prevent initThread from running more than once per fragment instance
    private var threadInitialized = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        myUserId  = PrefsManager.getUserId(requireContext())
        chatMode  = arguments?.getString("CHAT_MODE") ?: "bot"
        chatTitle = arguments?.getString("CHAT_TITLE") ?: chatTitle
        chatSubtitle = arguments?.getString("CHAT_SUBTITLE") ?: chatSubtitle
        peerId    = arguments?.getInt("PEER_ID", -1) ?: -1
        threadId  = arguments?.getInt("THREAD_ID", -1) ?: -1

        Log.d("CHAT", "init: mode=$chatMode myUserId=$myUserId threadId=$threadId peerId=$peerId")

        adapter = ChatAdapter(messages, myUserId.toString())
        binding.rvChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.rvChat.adapter = adapter

        updateToolbar()

        binding.btnBack.setOnClickListener { requireActivity().finish() }
        binding.btnSend.setOnClickListener { sendMessage() }
        binding.etMessage.setOnEditorActionListener { _, _, _ ->
            sendMessage()
            true
        }

        // Only init once per instance — prevents double-calling on orientation change
        if (!threadInitialized) {
            threadInitialized = true
            if (threadId > 0) {
                startPolling()
            } else {
                initThread()
            }
        }
    }

    // ── Thread Initialization (called once) ───────────────────────────────────
    private fun initThread() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = when {
                    chatMode == "direct" && peerId > 0 -> HoustdRepository.startDirectChat(peerId)
                    chatMode == "support" && peerId > 0 -> HoustdRepository.startDirectChat(peerId)
                    else -> HoustdRepository.startBotChat()
                }
                result.onSuccess { id ->
                    Log.d("CHAT", "Thread ready: id=$id")
                    threadId = id
                    startPolling()
                }.onFailure { e ->
                    showToast("Could not start chat: ${e.message}")
                }
            } catch (e: Exception) {
                showToast("Error: ${e.message}")
            }
        }
    }

    // ── Polling ────────────────────────────────────────────────────────────────
    // Uses repeatOnLifecycle(STARTED) → auto-pauses when app is backgrounded,
    // resumes when foregrounded. No leaked jobs.
    private fun startPolling() {
        // Cancel any existing poll before starting a new one
        pollJob?.cancel()
        lastMessageCount = -1

        pollJob = viewLifecycleOwner.lifecycleScope.launch {
            // repeatOnLifecycle automatically cancels the inner block when lifecycle < STARTED
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    if (threadId > 0) {
                        fetchMessages()
                    }
                    delay(3000)
                }
            }
        }
    }

    private suspend fun fetchMessages() {
        val result = HoustdRepository.getChatMessages(threadId)
        result.onSuccess { msgs ->
            if (msgs.size != lastMessageCount) {
                lastMessageCount = msgs.size
                val mapped = msgs.map { dto ->
                    val isBot = (dto.senderId == null)
                    ChatMessage(
                        id         = dto.id.toString(),
                        senderId   = if (isBot) "bot" else dto.senderId.toString(),
                        senderName = when {
                            isBot              -> "Houstd Bot"
                            dto.senderId == myUserId -> "Me"
                            else               -> chatTitle
                        },
                        text      = dto.text,
                        timestamp = dto.timestamp,
                        isRead    = dto.isRead,
                        type      = if (isBot && messages.isEmpty()) MessageType.SYSTEM
                                    else MessageType.TEXT
                    )
                }
                messages.clear()
                messages.addAll(mapped)
                adapter.notifyDataSetChanged()
                scrollToBottom()
            }
        }.onFailure { e ->
            Log.e("CHAT", "Poll error: ${e.message}")
        }
    }

    // ── Send Message ───────────────────────────────────────────────────────────
    private fun sendMessage() {
        val text = binding.etMessage.text.toString().trim()
        if (text.isEmpty() || threadId <= 0) return

        binding.etMessage.text.clear()
        binding.btnSend.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = HoustdRepository.sendChatMessage(threadId, text)
                result.onSuccess { envelope ->
                    Log.d("CHAT", "Sent OK: action=${envelope.action} newThread=${envelope.newThreadId}")

                    if (envelope.action == "TRANSFER_TO_ADMIN" && envelope.newThreadId != null) {
                        // Switch to the admin support thread
                        threadId = envelope.newThreadId
                        chatTitle    = "Admin 🟢"
                        chatSubtitle = "Connected to a live admin"
                        updateToolbar()
                        messages.clear()
                        lastMessageCount = -1
                        adapter.notifyDataSetChanged()
                        // startPolling cancels old job and begins polling the new threadId
                        startPolling()
                    } else {
                        // Force an immediate fetch after sending
                        lastMessageCount = -1
                        fetchMessages()
                    }
                }.onFailure { e ->
                    showToast("Failed to send: ${e.message}")
                }
            } catch (e: Exception) {
                showToast("Error: ${e.message}")
            } finally {
                _binding?.btnSend?.isEnabled = true
            }
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────
    private fun updateToolbar() {
        _binding?.tvChatTitle?.text    = chatTitle
        _binding?.tvChatSubtitle?.text = chatSubtitle
    }

    private fun scrollToBottom() {
        if (messages.isNotEmpty()) {
            binding.rvChat.smoothScrollToPosition(messages.size - 1)
        }
    }

    private fun showToast(msg: String) {
        if (isAdded) Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        pollJob?.cancel()
        pollJob = null
        _binding = null
        super.onDestroyView()
    }
}

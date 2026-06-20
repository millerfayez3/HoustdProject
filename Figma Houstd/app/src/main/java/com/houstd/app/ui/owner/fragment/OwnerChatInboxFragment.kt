package com.houstd.app.ui.owner.fragment

import android.content.Intent
import android.os.Bundle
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
import com.houstd.app.databinding.FragmentAdminChatInboxBinding
import com.houstd.app.ui.chat.ChatHostActivity
import com.houstd.app.ui.chat.ChatThread
import com.houstd.app.ui.chat.ChatThreadAdapter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class OwnerChatInboxFragment : Fragment() {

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
                    threadId    = t.id,
                    userId      = t.peerId ?: -1,
                    userName    = t.peerName,
                    userRole    = t.peerRole,
                    type        = t.type,
                    lastMessage = "",
                    time        = ""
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

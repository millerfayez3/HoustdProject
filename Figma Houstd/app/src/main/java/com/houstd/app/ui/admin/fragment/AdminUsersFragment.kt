package com.houstd.app.ui.admin.fragment

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.R
import com.houstd.app.data.model.User
import com.houstd.app.data.model.UserRole
import com.houstd.app.databinding.FragmentAdminUsersBinding
import com.houstd.app.ui.adapter.AdminUserAdapter
import com.houstd.app.ui.admin.AdminUserDetailsActivity
import com.houstd.app.ui.chat.ChatHostActivity
import kotlinx.coroutines.launch
import com.houstd.app.util.PrefsManager

class AdminUsersFragment : Fragment() {
    private var _binding: FragmentAdminUsersBinding? = null
    private val binding get() = _binding!!
    private var activeRole: UserRole? = null
    private var showBlockedOnly: Boolean = false
    private lateinit var adapter: AdminUserAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminUserAdapter(emptyList(), ::showUserDetails, ::openChat, ::confirmDelete)
        binding.rvUsers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUsers.adapter = adapter

        val filters = listOf(binding.filterAll, binding.filterStudents, binding.filterOwners, binding.filterBlocked)
        filters.forEachIndexed { index, textView ->
            textView.setOnClickListener {
                filters.forEach { chip ->
                    chip.setBackgroundResource(R.drawable.bg_chip_unselected)
                    chip.setTextColor(requireContext().getColor(R.color.text_secondary))
                }
                textView.setBackgroundResource(R.drawable.bg_chip_selected)
                textView.setTextColor(requireContext().getColor(R.color.white))
                
                showBlockedOnly = index == 3
                activeRole = when (index) {
                    1 -> UserRole.STUDENT
                    2 -> UserRole.OWNER
                    else -> null
                }
                refresh()
            }
        }

        binding.etSearch.doAfterTextChanged { refresh() }
        refresh()
    }

    private fun refresh() {
        val query = binding.etSearch.text.toString().lowercase()
        lifecycleScope.launch {
            val res = com.houstd.app.data.repository.HoustdRepository.loadAdminUsers()
            res.onSuccess { dtoList ->
                val users = dtoList.map {
                    User(
                        id = it.id.toString(),
                        name = it.name ?: "",
                        email = it.email ?: "",
                        role = when (it.role?.lowercase()) {
                            "owner" -> UserRole.OWNER
                            "admin" -> UserRole.ADMIN
                            else -> UserRole.STUDENT
                        },
                        phone = it.phone ?: "",
                        isBlocked = it.status?.equals("blocked", ignoreCase = true) == true,
                        idFront = it.idFront,
                        idBack = it.idBack,
                        signatureUrl = it.signature,
                        photoUrl = it.photo,
                        status = it.status
                    )
                }.filter { u ->
                    (if (showBlockedOnly) u.isBlocked else (activeRole == null || u.role == activeRole)) &&
                    (query.isEmpty() || u.name.lowercase().contains(query) || u.email.lowercase().contains(query))
                }
                adapter.updateData(users)
            }.onFailure {
                Toast.makeText(requireContext(), "Failed to load users: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showUserDetails(user: User) {
        val intent = Intent(requireContext(), AdminUserDetailsActivity::class.java).apply {
            putExtra("USER_NAME", user.name)
            putExtra("USER_EMAIL", user.email)
            putExtra("USER_PHONE", user.phone)
            putExtra("USER_ROLE", user.role.name)
            putExtra("USER_PHOTO", user.photoUrl)
            putExtra("USER_SIGNATURE", user.signatureUrl)
            putExtra("USER_ID_FRONT", user.idFront)
            putExtra("USER_ID_BACK", user.idBack)
            putExtra("USER_STATUS", user.status)
        }
        startActivity(intent)
    }

    private fun openChat(user: User) {
        val adminName = PrefsManager.getUserName(requireContext())
        val userIdInt = user.id.toIntOrNull()
        if (userIdInt == null) {
            Toast.makeText(requireContext(), "Invalid user ID", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            com.houstd.app.data.repository.HoustdRepository.startDirectChat(userIdInt).onSuccess { threadId ->
                startActivity(Intent(requireContext(), ChatHostActivity::class.java).apply {
                    putExtra("ROLE", "admin")
                    putExtra("USER_NAME", adminName)
                    putExtra("THREAD_ID", threadId)
                    putExtra("CHAT_TITLE", user.name)
                    putExtra("CHAT_SUBTITLE", user.role.name.lowercase().replaceFirstChar { it.uppercase() })
                    putExtra("PEER_ID", user.id)
                    putExtra("PEER_ROLE", user.role.name)
                })
            }.onFailure { err ->
                Toast.makeText(requireContext(), "Failed to start chat: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(user: User) {
        AlertDialog.Builder(requireContext())
            .setTitle("Block ${user.name}?")
            .setMessage("This will block the user account from logging in.")
            .setPositiveButton("Block") { _, _ ->
                lifecycleScope.launch {
                    val userIdInt = user.id.toIntOrNull()
                    if (userIdInt != null) {
                        val res = com.houstd.app.data.repository.HoustdRepository.adminDeleteUser(userIdInt)
                        if (res.isSuccess) {
                            Toast.makeText(requireContext(), "${user.name} blocked", Toast.LENGTH_SHORT).show()
                            refresh()
                        } else {
                            Toast.makeText(requireContext(), "Failed: ${res.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(requireContext(), "Invalid user ID", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

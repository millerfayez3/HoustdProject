package com.houstd.app.ui.admin.fragment

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.data.model.RequestStatus
import com.houstd.app.databinding.FragmentAdminRequestsBinding
import com.houstd.app.ui.adapter.RequestAdapter
import com.houstd.app.ui.chat.ChatHostActivity
import com.houstd.app.ui.owner.RequestDetailActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.data.repository.HoustdRepository

class AdminRequestsFragment : Fragment() {
    private var _binding: FragmentAdminRequestsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvRequests.layoutManager = LinearLayoutManager(requireContext())
        val adapter = RequestAdapter(emptyList()) { request ->
            startActivity(Intent(requireContext(), RequestDetailActivity::class.java).apply {
                putExtra("REQUEST_ID", request.id)
                putExtra("OPEN_AS", "admin")
            })
        }
        binding.rvRequests.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            HoustdRepository.loadAdminBookings().onSuccess { bookings ->
                adapter.updateData(bookings)
            }.onFailure { err ->
                android.widget.Toast.makeText(requireContext(), err.message ?: "Failed to load bookings", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

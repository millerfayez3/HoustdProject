package com.houstd.app.ui.admin.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.data.model.AppActivity
import com.houstd.app.data.model.RequestStatus
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentAdminLogsBinding
import com.houstd.app.ui.adapter.AdminActivityAdapter
import kotlinx.coroutines.launch

class AdminLogsFragment : Fragment() {
    private var _binding: FragmentAdminLogsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminLogsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvLogs.layoutManager = LinearLayoutManager(requireContext())
        loadLogs()
    }

    private fun loadLogs() {
        lifecycleScope.launch {
            val verifications = HoustdRepository.loadAdminVerifications().getOrElse { emptyList() }
            val pendingUnits = HoustdRepository.getAdminUnits("PENDING").getOrElse { emptyList() }
            val bookings = HoustdRepository.loadAdminBookings().getOrElse { emptyList() }

            val verActivities = verifications.filter { it.status.lowercase() == "pending" }.map {
                AppActivity(
                    id = "ver_${it.id}",
                    title = "User Verification Request",
                    description = "Verification requested by ${it.user?.name ?: "User #${it.userId}"} (${it.type})",
                    timestamp = System.currentTimeMillis() - 300000
                )
            }

            val unitActivities = pendingUnits.map {
                AppActivity(
                    id = "unit_${it.id}",
                    title = "Property Approval Needed",
                    description = "Property '${it.name}' at ${it.location} needs review",
                    timestamp = System.currentTimeMillis() - 600000
                )
            }

            val bookingActivities = bookings.filter { it.status == RequestStatus.PENDING }.map {
                AppActivity(
                    id = "book_${it.id}",
                    title = "Booking Request",
                    description = "Booking request #${it.id} is pending approval",
                    timestamp = System.currentTimeMillis() - 900000
                )
            }

            val allActivities = verActivities + unitActivities + bookingActivities
            binding.rvLogs.adapter = AdminActivityAdapter(allActivities)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

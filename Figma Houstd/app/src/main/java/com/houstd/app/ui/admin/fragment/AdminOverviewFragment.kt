package com.houstd.app.ui.admin.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.R
import com.houstd.app.data.model.RequestStatus
import com.houstd.app.data.model.AppActivity
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentAdminOverviewBinding
import com.houstd.app.ui.adapter.AdminActivityAdapter
import com.houstd.app.ui.admin.AdminDashboardActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch

class AdminOverviewFragment : Fragment() {
    private var _binding: FragmentAdminOverviewBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvRecentActivity.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentActivity.adapter = AdminActivityAdapter(emptyList())

        setupClickListeners()
        loadAvatar()

        lifecycleScope.launch {
            val token = PrefsManager.getAuthToken(requireContext())
            if (!token.isNullOrBlank()) {
                HoustdRepository.loadAdminStats().fold(
                    onSuccess = { (users, units, pending) ->
                        binding.tvTotalUsers.text = users.toString()
                        binding.tvTotalProperties.text = units.toString()
                        binding.tvPendingRequests.text = pending.toString()
                        binding.tvApprovedScans.text = units.toString()
                    },
                    onFailure = { e -> Toast.makeText(requireContext(), e.message ?: "Failed to load admin stats", Toast.LENGTH_LONG).show() },
                )

                // Load live activities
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

                val deletionRequests = HoustdRepository.loadAdminDeletionRequests().getOrElse { emptyList() }
                val delActivities = deletionRequests.map {
                    AppActivity(
                        id = "del_${it.id}",
                        title = "Property Deletion Request",
                        description = "Owner wants to delete property '${it.name}' at ${it.location}",
                        timestamp = System.currentTimeMillis() - 400000
                    )
                }

                val allActivities = (verActivities + unitActivities + bookingActivities + delActivities).sortedByDescending { it.timestamp }.take(5)
                binding.rvRecentActivity.adapter = AdminActivityAdapter(allActivities)
            } else {
                binding.tvTotalUsers.text = "0"
                binding.tvTotalProperties.text = "0"
                binding.tvPendingRequests.text = "0"
                binding.tvApprovedScans.text = "0"
            }
        }
    }

    private fun setupClickListeners() {
        binding.ivAdminAvatar.setOnClickListener {
            (activity as? AdminDashboardActivity)?.navigateToProfile()
        }
        (binding.tvTotalUsers.parent as? View)?.setOnClickListener {
            (activity as? AdminDashboardActivity)?.navigateToUsers()
        }
        (binding.tvTotalProperties.parent as? View)?.setOnClickListener {
            (activity as? AdminDashboardActivity)?.navigateToProperties()
        }
        (binding.tvPendingRequests.parent as? View)?.setOnClickListener {
            (activity as? AdminDashboardActivity)?.navigateToRequests()
        }
        (binding.tvApprovedScans.parent as? View)?.setOnClickListener {
            (activity as? AdminDashboardActivity)?.navigateToProperties()
        }
    }

    override fun onResume() {
        super.onResume()
        loadAvatar()
    }

    private fun loadAvatar() {
        val avatarUri = PrefsManager.getProfileImage(requireContext())
        binding.ivAdminAvatar.loadLocalImage(avatarUri, R.drawable.ic_profile)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

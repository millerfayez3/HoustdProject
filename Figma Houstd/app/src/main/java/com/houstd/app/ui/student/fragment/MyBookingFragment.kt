package com.houstd.app.ui.student.fragment

import android.content.Intent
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
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentMyBookingBinding
import com.houstd.app.ui.adapter.RequestAdapter
import com.houstd.app.ui.owner.RequestDetailActivity
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch
import com.houstd.app.ui.common.loadLocalImage

class MyBookingFragment(userName: String) : Fragment() {
    private var _binding: FragmentMyBookingBinding? = null
    private val binding get() = _binding!!

    private var allBookings = listOf<com.houstd.app.data.model.BookingRequest>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMyBookingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val name = PrefsManager.getUserName(requireContext())

        val adapter = RequestAdapter(emptyList()) { request ->
            startActivity(Intent(requireContext(), RequestDetailActivity::class.java).apply {
                putExtra("REQUEST_ID", request.id)
                putExtra("OPEN_AS", "student")
            })
        }
        binding.rvBookings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBookings.adapter = adapter

        binding.tvGreetingName.text = "${name.split(" ").firstOrNull() ?: name}!"


        val filters = listOf(binding.filterAll, binding.filterPending, binding.filterApproved)
        filters.forEachIndexed { index, filterView ->
            filterView.setOnClickListener {
                filters.forEach { chip ->
                    chip.setBackgroundResource(R.drawable.bg_chip_unselected)
                    chip.setTextColor(requireContext().getColor(R.color.text_secondary))
                }
                filterView.setBackgroundResource(R.drawable.bg_chip_selected)
                filterView.setTextColor(requireContext().getColor(R.color.white))

                val filtered = when (index) {
                    1 -> allBookings.filter { it.status == RequestStatus.PENDING }
                    2 -> allBookings.filter { it.status == RequestStatus.APPROVED }
                    else -> allBookings
                }
                adapter.updateData(filtered)
            }
        }

        loadBookings(adapter)

        binding.btnNotification.setOnClickListener {
            startActivity(Intent(requireContext(), com.houstd.app.ui.common.NotificationsActivity::class.java))
        }

        binding.ivAvatar.setOnClickListener {
            (activity as? com.houstd.app.ui.student.StudentHomeActivity)?.navigateToProfile()
        }

        loadAvatar()
    }

    override fun onResume() {
        super.onResume()
        loadAvatar()
    }

    private fun loadAvatar() {
        val avatarUri = PrefsManager.getProfileImage(requireContext())
        binding.ivAvatar.loadLocalImage(avatarUri, R.drawable.placeholder_avatar)
    }

    private fun loadBookings(adapter: RequestAdapter) {
        lifecycleScope.launch {
            val token = PrefsManager.getAuthToken(requireContext())
            allBookings = if (!token.isNullOrBlank()) {
                HoustdRepository.loadStudentBookings().getOrElse { err ->
                    Toast.makeText(requireContext(), err.message ?: "Could not load bookings", Toast.LENGTH_LONG).show()
                    emptyList()
                }
            } else {
                emptyList()
            }
            adapter.updateData(allBookings)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.houstd.app.ui.owner.fragment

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
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.FragmentOwnerHomeBinding
import com.houstd.app.ui.adapter.PropertyGridAdapter
import com.houstd.app.ui.adapter.RequestAdapter
import com.houstd.app.ui.common.NotificationsActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.ui.owner.AddPropertyWizardActivity
import com.houstd.app.ui.owner.OwnerHomeActivity
import com.houstd.app.ui.owner.RequestDetailActivity
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch

class OwnerHomeFragment : Fragment() {
    private var _binding: FragmentOwnerHomeBinding? = null
    private val binding get() = _binding!!

    companion object {
        fun newInstance(userName: String) = OwnerHomeFragment().apply {
            arguments = Bundle().apply { putString("USER_NAME", userName) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOwnerHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val displayName = PrefsManager.getUserName(requireContext())
        binding.tvGreetingName.text = "$displayName!"

        val propsAdapter = PropertyGridAdapter(emptyList()) { property ->
            startActivity(Intent(requireContext(), AddPropertyWizardActivity::class.java).apply {
                putExtra("PROPERTY_ID", property.id)
            })
        }
        binding.rvMyProperties.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvMyProperties.adapter = propsAdapter

        val reqAdapter = RequestAdapter(emptyList()) { req ->
            startActivity(Intent(requireContext(), RequestDetailActivity::class.java).apply {
                putExtra("REQUEST_ID", req.id)
                putExtra("OPEN_AS", "owner")
            })
        }
        binding.rvRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRequests.adapter = reqAdapter

        loadOwnerData(propsAdapter, reqAdapter)

        binding.btnNotification.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.ivAvatar.setOnClickListener {
            (activity as? OwnerHomeActivity)?.navigateToProfile()
        }

        binding.tvViewAllApts.setOnClickListener {
            startActivity(Intent(requireContext(), AddPropertyWizardActivity::class.java))
        }
        binding.tvViewAllRequests.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, OwnerRequestsFragment())
                .commit()
        }

        loadAvatar()
    }

    private fun loadOwnerData(propsAdapter: PropertyGridAdapter, reqAdapter: RequestAdapter) {
        lifecycleScope.launch {
            val token = PrefsManager.getAuthToken(requireContext())
            if (token.isNullOrBlank()) {
                propsAdapter.updateData(emptyList())
                reqAdapter.updateData(emptyList())
                binding.tvTotalViews.text = "0"
                binding.tvTotalBookings.text = "0"
                return@launch
            }
            HoustdRepository.loadOwnerUnits().fold(
                onSuccess = { propsAdapter.updateData(it) },
                onFailure = { e -> Toast.makeText(requireContext(), e.message, Toast.LENGTH_LONG).show() },
            )
            HoustdRepository.loadOwnerRequests().fold(
                onSuccess = { reqAdapter.updateData(it) },
                onFailure = { e -> Toast.makeText(requireContext(), e.message, Toast.LENGTH_LONG).show() },
            )
            HoustdRepository.loadOwnerStats().fold(
                onSuccess = { stats ->
                    val views = stats.totalViews ?: 0
                    val bookings = stats.bookingsTotal ?: 0
                    binding.tvTotalViews.text =
                        if (views > 1000) String.format("%.1fk", views / 1000.0) else views.toString()
                    binding.tvTotalBookings.text = bookings.toString()

                    // Update performance chart
                    val weeklyViews = stats.weeklyViews ?: listOf(0, 0, 0, 0, 0, 0, 0)
                    val maxViews = weeklyViews.maxOrNull()?.coerceAtLeast(1) ?: 1
                    val bars = listOf(
                        binding.barMon, binding.barTue, binding.barWed,
                        binding.barThu, binding.barFri, binding.barSat, binding.barSun
                    )
                    
                    val maxBarHeightDp = 100f
                    val density = resources.displayMetrics.density

                    bars.forEachIndexed { index, bar ->
                        val dayViews = weeklyViews.getOrElse(index) { 0 }
                        val heightDp = (dayViews.toFloat() / maxViews.toFloat()) * maxBarHeightDp
                        
                        // Minimum height of 4dp so it's visible even if 0
                        val finalHeightPx = (heightDp.coerceAtLeast(4f) * density).toInt()
                        
                        val lp = bar.layoutParams
                        lp.height = finalHeightPx
                        bar.layoutParams = lp
                        
                        // Set alpha based on height
                        bar.alpha = 0.3f + (0.7f * (dayViews.toFloat() / maxViews.toFloat()))
                    }
                },
                onFailure = { e -> Toast.makeText(requireContext(), e.message, Toast.LENGTH_LONG).show() },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        loadAvatar()
    }

    private fun loadAvatar() {
        val avatarUri = PrefsManager.getProfileImage(requireContext())
        binding.ivAvatar.loadLocalImage(avatarUri, R.drawable.placeholder_avatar)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

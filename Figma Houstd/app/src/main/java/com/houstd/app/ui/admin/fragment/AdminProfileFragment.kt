package com.houstd.app.ui.admin.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.houstd.app.R
import com.houstd.app.databinding.FragmentStudentProfileBinding
import com.houstd.app.ui.auth.SignInActivity
import com.houstd.app.ui.common.EditProfileActivity
import com.houstd.app.ui.common.NotificationsActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.util.PrefsManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.data.repository.HoustdRepository

class AdminProfileFragment : Fragment() {
    private var _binding: FragmentStudentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val userName = PrefsManager.getUserName(requireContext())
        val userEmail = PrefsManager.getUserEmail(requireContext())
        
        binding.tvUserName.text = userName
        binding.tvUserEmail.text = userEmail
        binding.tvGreetingName.text = "Administrator"
        
        // Admin specific stats labels
        (binding.statsRow.getChildAt(0) as? ViewGroup)?.let {
            for (i in 0 until it.childCount) {
                val child = it.getChildAt(i)
                if (child is android.widget.TextView && child.text == "Bookings") {
                    child.text = "Properties"
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            HoustdRepository.loadAdminStats().onSuccess { stats ->
                binding.tvListingCount.text = stats.second.toString()
                binding.tvReviewCount.text = stats.first.toString()
            }.onFailure {
                binding.tvListingCount.text = "0"
                binding.tvReviewCount.text = "0"
            }
        }

        // Change Reviews to Users
        (binding.statsRow.getChildAt(1) as? ViewGroup)?.let {
            for (i in 0 until it.childCount) {
                val child = it.getChildAt(i)
                if (child is android.widget.TextView && child.text == "Reviews") {
                    child.text = "Users"
                }
            }
        }

        val avatarUri = PrefsManager.getProfileImage(requireContext())
        if (!avatarUri.isNullOrBlank()) {
            binding.ivBigAvatar.loadLocalImage(avatarUri, R.drawable.ic_profile)
        } else {
            binding.ivBigAvatar.setImageResource(R.drawable.ic_profile)
        }

        binding.rowEditProfile.setOnClickListener {
            Toast.makeText(requireContext(), "Admin profile editing is restricted.", Toast.LENGTH_SHORT).show()
        }
        binding.rowChangePassword.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java).apply {
                putExtra("OPEN_PASSWORD", true)
            })
        }
        binding.rowNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.rowTransactions.visibility = View.GONE

        setupDarkMode()

        binding.btnEditAvatar.visibility = View.GONE
        
        binding.btnLogout.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                HoustdRepository.logout(requireContext())
                startActivity(Intent(requireContext(), SignInActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
        }
    }

    private fun setupDarkMode() {
        val currentMode = PrefsManager.getThemeMode(requireContext())
        binding.switchDarkMode.isChecked = currentMode == 2

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val newMode = if (isChecked) 2 else 1
            PrefsManager.setThemeMode(requireContext(), newMode)
            val appCompatMode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.setDefaultNightMode(appCompatMode)
            activity?.recreate()
        }
        
        binding.rowDarkMode.setOnClickListener {
            binding.switchDarkMode.isChecked = !binding.switchDarkMode.isChecked
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

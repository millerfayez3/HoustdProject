package com.houstd.app.ui.student.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import kotlinx.coroutines.launch
import com.houstd.app.R
import com.houstd.app.databinding.FragmentStudentProfileBinding
import com.houstd.app.ui.auth.SignInActivity
import com.houstd.app.ui.common.EditProfileActivity
import com.houstd.app.ui.common.NotificationsActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.util.PrefsManager
import androidx.appcompat.app.AppCompatDelegate

class StudentProfileFragment : Fragment() {
    private var _binding: FragmentStudentProfileBinding? = null
    private val binding get() = _binding!!

    private val photoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null || _binding == null) return@registerForActivityResult
        
        val name = PrefsManager.getUserName(requireContext())
        val email = PrefsManager.getUserEmail(requireContext())
        val phone = PrefsManager.getUserPhone(requireContext())
        
        lifecycleScope.launch {
            val res = HoustdRepository.updateProfile(requireContext(), name, email, phone, uri.toString())
            if (res.isSuccess) {
                PrefsManager.setProfileImage(requireContext(), uri.toString())
                binding.ivBigAvatar.loadLocalImage(uri.toString(), R.drawable.placeholder_avatar)
                Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Failed to upload photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        fun newInstance(userName: String, email: String) = StudentProfileFragment().apply {
            arguments = Bundle().apply {
                putString("USER_NAME", userName)
                putString("USER_EMAIL", email)
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val name = PrefsManager.getUserName(requireContext())
        val email = PrefsManager.getUserEmail(requireContext())
        val avatarUri = PrefsManager.getProfileImage(requireContext())

        binding.tvUserName.text = name
        binding.tvUserEmail.text = email
        binding.tvGreetingName.text = "${name.split(" ").firstOrNull() ?: name}!"
        binding.tvListingCount.text = "-"
        binding.tvReviewCount.text = "-"

        lifecycleScope.launch {
            val statsRes = HoustdRepository.loadStudentStats()
            statsRes.onSuccess { stats ->
                binding.tvListingCount.text = (stats.bookingsTotal ?: 0).toString()
                binding.tvReviewCount.text = (stats.reviewsTotal ?: 0).toString()
            }
        }

        binding.ivBigAvatar.loadLocalImage(avatarUri, R.drawable.placeholder_avatar)

        binding.statsRow.findViewById<View>(R.id.btnBookings).setOnClickListener {
            (activity as? com.houstd.app.ui.student.StudentHomeActivity)?.navigateToBookings()
        }
        binding.statsRow.findViewById<View>(R.id.btnReviews).setOnClickListener {
            Toast.makeText(requireContext(), "My Reviews feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        binding.rowEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.rowChangePassword.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java).apply {
                putExtra("OPEN_PASSWORD", true)
            })
        }
        binding.rowNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.rowTransactions.setOnClickListener {
            startActivity(Intent(requireContext(), com.houstd.app.ui.student.TransactionHistoryActivity::class.java))
        }

        // Dark Mode Switch
        setupDarkMode()

        binding.btnEditAvatar.setOnClickListener {
            photoPicker.launch("image/*")
        }
        binding.btnLogout.setOnClickListener {
            lifecycleScope.launch {
                HoustdRepository.logout(requireContext())
                startActivity(Intent(requireContext(), SignInActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
        }
    }

    private fun setupDarkMode() {
        val currentMode = PrefsManager.getThemeMode(requireContext())
        binding.switchDarkMode.isChecked = currentMode == 2 // 2 is Dark

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val newMode = if (isChecked) 2 else 1 // 2 for Dark, 1 for Light
            PrefsManager.setThemeMode(requireContext(), newMode)
            
            val appCompatMode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            AppCompatDelegate.setDefaultNightMode(appCompatMode)
            
            // Recreating the activity to apply theme immediately
            activity?.recreate()
        }
        
        binding.rowDarkMode.setOnClickListener {
            binding.switchDarkMode.isChecked = !binding.switchDarkMode.isChecked
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

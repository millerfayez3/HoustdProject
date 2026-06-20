package com.houstd.app.ui.student.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.houstd.app.databinding.FragmentStudentMoreBinding
import com.houstd.app.ui.auth.SignInActivity
import com.houstd.app.ui.common.ChangePasswordActivity
import com.houstd.app.ui.common.EditProfileActivity
import com.houstd.app.ui.common.NotificationsActivity
import com.houstd.app.util.PrefsManager

class StudentMoreFragment : Fragment() {

    private var _binding: FragmentStudentMoreBinding? = null
    private val binding get() = _binding!!

    companion object {
        fun newInstance(userName: String = "", userEmail: String = "") =
            StudentMoreFragment().apply {
                arguments = Bundle().apply {
                    putString("USER_NAME", userName)
                    putString("USER_EMAIL", userEmail)
                }
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudentMoreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = arguments?.getString("USER_NAME")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserName(requireContext()).ifBlank { "Student" }
        val email = arguments?.getString("USER_EMAIL")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserEmail(requireContext())
        binding.tvUserName.text      = name
        binding.tvUserEmail.text     = email
        binding.tvGreetingName.text  = "${name.split(" ").first()}!"

        binding.rowEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.rowChangePassword.setOnClickListener {
            startActivity(Intent(requireContext(), ChangePasswordActivity::class.java))
        }
        binding.rowNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.btnNotification.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.btnLogout.setOnClickListener {
            startActivity(Intent(requireContext(), SignInActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.houstd.app.ui.owner.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.houstd.app.databinding.FragmentAdminMoreBinding
import com.houstd.app.ui.auth.SignInActivity

class OwnerMoreFragment : Fragment() {
    private var _binding: FragmentAdminMoreBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminMoreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvAdminName.text  = "Property Owner"
        binding.tvAdminEmail.text = "mathew@email.com"
        binding.btnLogout.setOnClickListener {
            startActivity(Intent(requireContext(), SignInActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

package com.houstd.app.ui.student.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.houstd.app.databinding.FragmentStudentFavoritesBinding
import com.houstd.app.ui.adapter.PropertyGridAdapter
import com.houstd.app.ui.student.PropertyDetailActivity
import com.houstd.app.util.PrefsManager
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.R

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.data.repository.HoustdRepository
import android.widget.Toast

class FavoritesFragment : Fragment() {
    private var _binding: FragmentStudentFavoritesBinding? = null
    private val binding get() = _binding!!

    companion object {
        fun newInstance(userName: String) = FavoritesFragment().apply {
            arguments = Bundle().apply { putString("USER_NAME", userName) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentFavoritesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val userName = arguments?.getString("USER_NAME")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserName(requireContext()).ifBlank { "Student" }
        binding.tvGreetingName.text = "$userName!"

        binding.rvFavorites.layoutManager = GridLayoutManager(requireContext(), 2)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = HoustdRepository.loadFavorites()
                res.onSuccess { favorites ->
                    val hasFavorites = favorites.isNotEmpty()
                    binding.emptyIconContainer.visibility = if (hasFavorites) View.GONE else View.VISIBLE
                    binding.tvEmptyTitle.visibility = if (hasFavorites) View.GONE else View.VISIBLE
                    binding.tvEmptyBold.visibility = if (hasFavorites) View.GONE else View.VISIBLE
                    binding.tvEmptyBody.visibility = if (hasFavorites) View.GONE else View.VISIBLE
                    binding.rvFavorites.visibility = if (hasFavorites) View.VISIBLE else View.GONE
            
                    if (hasFavorites) {
                        binding.rvFavorites.adapter = PropertyGridAdapter(favorites) { property ->
                            startActivity(Intent(requireContext(), PropertyDetailActivity::class.java).apply {
                                putExtra("PROPERTY_ID", property.id)
                            })
                        }
                    }
                }.onFailure {
                    Toast.makeText(requireContext(), "Failed to load favorites: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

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

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

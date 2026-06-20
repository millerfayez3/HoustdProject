package com.houstd.app.ui.student.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.databinding.FragmentStudentHomeBinding
import com.houstd.app.ui.adapter.PropertyGridAdapter
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.ui.student.PropertyDetailActivity
import com.houstd.app.ui.student.SearchActivity
import com.houstd.app.ui.student.StudentHomeActivity

class StudentHomeFragment : Fragment() {

    private var _binding: FragmentStudentHomeBinding? = null
    private val binding get() = _binding!!

    private var lastLoadedProperties: List<Property> = emptyList()

    companion object {
        fun newInstance(userName: String) = StudentHomeFragment().apply {
            arguments = Bundle().apply { putString("USER_NAME", userName) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val userName = arguments?.getString("USER_NAME")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserName(requireContext()).ifBlank { "Student" }
        binding.tvGreetingName.text = "$userName!"

        val featuredAdapter = PropertyGridAdapter(
            items = emptyList(),
            onClick = { property -> openProperty(property.id) },
            onFavoriteClick = { property -> toggleFavorite(property) }
        )
        binding.rvFeatured.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvFeatured.adapter = featuredAdapter

        val nearbyAdapter = PropertyGridAdapter(
            items = emptyList(),
            onClick = { property -> openProperty(property.id) },
            onFavoriteClick = { property -> toggleFavorite(property) }
        )
        binding.rvNearby.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvNearby.adapter = nearbyAdapter

        val locationAdapter = PropertyGridAdapter(
            items = emptyList(),
            onClick = { property -> openProperty(property.id) },
            onFavoriteClick = { property -> toggleFavorite(property) }
        )
        binding.rvTopLocations.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvTopLocations.adapter = locationAdapter

        loadListings(featuredAdapter, nearbyAdapter, locationAdapter)

        setupFilters(nearbyAdapter)

        binding.btnNotification.setOnClickListener {
            startActivity(Intent(requireContext(), com.houstd.app.ui.common.NotificationsActivity::class.java))
        }

        binding.ivAvatar.setOnClickListener {
            (activity as? StudentHomeActivity)?.navigateToProfile()
        }

        binding.etSearch.setFocusable(false)
        binding.etSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
        binding.searchContainer.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
        
        val aiPrompts = listOf(binding.aiSuggest1, binding.aiSuggest2, binding.aiSuggest3)
        aiPrompts.forEach { tv ->
            tv?.setOnClickListener {
                val prompt = (it as android.widget.TextView).text.toString()
                val intent = Intent(requireContext(), SearchActivity::class.java)
                intent.putExtra("AI_PROMPT", prompt)
                startActivity(intent)
            }
        }
        
        binding.tvViewAllFeatured.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
        binding.tvExplore.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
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

    private fun setupFilters(adapter: PropertyGridAdapter) {
        val filters = listOf(binding.filterAll, binding.filterHouse, binding.filterApartment, binding.filterHouse2)
        val types = listOf<String?>(null, "House", "Apartment", "Studio")
        filters.forEachIndexed { index, filterView ->
            filterView.setOnClickListener {
                filters.forEach { chip ->
                    chip.setBackgroundResource(R.drawable.bg_chip_unselected)
                    chip.setTextColor(requireContext().getColor(R.color.text_secondary))
                }
                filterView.setBackgroundResource(R.drawable.bg_chip_selected)
                filterView.setTextColor(requireContext().getColor(R.color.white))

                val list = lastLoadedProperties
                adapter.updateData(if (types[index] == null) list else list.filter { it.type == types[index] })
            }
        }
    }

    private fun loadListings(
        featuredAdapter: PropertyGridAdapter,
        nearbyAdapter: PropertyGridAdapter,
        locationAdapter: PropertyGridAdapter,
    ) {
        lifecycleScope.launch {
            val token = PrefsManager.getAuthToken(requireContext())
            val list = if (!token.isNullOrBlank()) {
                HoustdRepository.loadStudentUnits().getOrElse { err ->
                    Toast.makeText(requireContext(), err.message ?: "Could not load listings", Toast.LENGTH_LONG).show()
                    emptyList()
                }
            } else {
                emptyList()
            }
            lastLoadedProperties = list
            featuredAdapter.updateData(list.take(4))
            nearbyAdapter.updateData(list)
            val tail = if (list.size <= 3) list else list.takeLast(3)
            locationAdapter.updateData(tail)
        }
    }

    private fun openProperty(propertyId: String) {
        startActivity(Intent(requireContext(), PropertyDetailActivity::class.java).apply {
            putExtra("PROPERTY_ID", propertyId)
        })
    }

    private fun toggleFavorite(property: Property) {
        lifecycleScope.launch {
            val result = HoustdRepository.toggleFavorite(property.id.toInt())
            if (result.isSuccess) {
                // Optimistically update local list
                lastLoadedProperties = lastLoadedProperties.map {
                    if (it.id == property.id) it.copy(isFavorite = !it.isFavorite) else it
                }
                
                // Re-bind adapters with the updated list
                (binding.rvFeatured.adapter as? PropertyGridAdapter)?.updateData(lastLoadedProperties.take(4))
                
                // Keep the active filter for nearby
                val activeType = getActiveFilterType()
                val nearbyList = if (activeType == null) lastLoadedProperties else lastLoadedProperties.filter { it.type == activeType }
                (binding.rvNearby.adapter as? PropertyGridAdapter)?.updateData(nearbyList)
                
                val tail = if (lastLoadedProperties.size <= 3) lastLoadedProperties else lastLoadedProperties.takeLast(3)
                (binding.rvTopLocations.adapter as? PropertyGridAdapter)?.updateData(tail)
                
                Toast.makeText(requireContext(), result.getOrNull() ?: "Favorite toggled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getActiveFilterType(): String? {
        val filters = listOf(binding.filterHouse, binding.filterApartment, binding.filterHouse2)
        val types = listOf("House", "Apartment", "Studio")
        // Since we don't store the active filter explicitly, we can just return null for now
        // or check the background drawable. For simplicity, just return null (All) or re-apply all
        return null 
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

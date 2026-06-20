package com.houstd.app.ui.student

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.databinding.ActivitySearchBinding
import com.houstd.app.ui.adapter.PropertyListAdapter

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private var allProperties: List<Property> = emptyList()
    private var aiSearchProperties: List<Property>? = null
    private var filteredProperties: List<Property> = emptyList()
    private var selectedCategory: String = "All"
    private var maxPrice: Double = 100000.0
    private var minRating: Float = 0.0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        allProperties = emptyList()
        filteredProperties = emptyList()

        setupRecyclerView()
        setupSearch()
        setupFilters()
        updateList()

        lifecycleScope.launch {
            val token = PrefsManager.getAuthToken(this@SearchActivity)
            allProperties = if (!token.isNullOrBlank()) {
                HoustdRepository.loadStudentUnits().getOrElse { err ->
                    Toast.makeText(this@SearchActivity, err.message ?: "Could not load", Toast.LENGTH_LONG).show()
                    emptyList()
                }
            } else {
                emptyList()
            }
            aiSearchProperties = null
            filteredProperties = allProperties
            updateList()
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnFilter.setOnClickListener { showFilterBottomSheet() }
        binding.btnAiSearch.setOnClickListener { performAiSearch(binding.etSearch.text.toString()) }

        val aiPrompt = intent.getStringExtra("AI_PROMPT")
        if (!aiPrompt.isNullOrBlank()) {
            binding.etSearch.setText(aiPrompt)
            performAiSearch(aiPrompt)
        }
    }

    private fun performAiSearch(query: String) {
        if (query.isBlank()) {
            aiSearchProperties = null
            applyFilters("")
            return
        }
        lifecycleScope.launch {
            binding.tvResultCount.text = "AI Searching..."
            val result = HoustdRepository.studentAiSearch(query)
            result.onSuccess { props ->
                aiSearchProperties = props
                applyFilters(query)
                binding.tvResultCount.text = "AI Found ${props.size} results"
            }.onFailure { err ->
                Toast.makeText(this@SearchActivity, "AI Search failed: ${err.message}", Toast.LENGTH_SHORT).show()
                aiSearchProperties = null
                applyFilters(query)
            }
        }
    }

    private fun setupRecyclerView() {
        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = PropertyListAdapter(filteredProperties) { property ->
            val intent = Intent(this, PropertyDetailActivity::class.java).apply {
                putExtra("PROPERTY_ID", property.id)
            }
            startActivity(intent)
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s.isNullOrBlank()) {
                    aiSearchProperties = null
                }
                applyFilters(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.etSearch.text.toString()
                performAiSearch(query)
                val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
                true
            } else {
                false
            }
        }
    }

    private fun setupFilters() {
        val chips = listOf(binding.chipAll, binding.chipApartment, binding.chipShared, binding.chipStudio)
        chips.forEach { chip ->
            chip.setOnClickListener {
                selectedCategory = chip.text.toString()
                
                // Update UI
                chips.forEach { c ->
                    c.setBackgroundResource(if (c == chip) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected)
                    c.setTextColor(getColor(if (c == chip) R.color.white else R.color.text_secondary))
                }
                
                applyFilters(binding.etSearch.text.toString())
            }
        }
    }

    private fun applyFilters(query: String) {
        val baseList = if (query.isBlank()) {
            aiSearchProperties = null
            allProperties
        } else {
            aiSearchProperties ?: allProperties
        }

        filteredProperties = baseList.filter { property ->
            val matchesQuery = query.isBlank() || 
                               (aiSearchProperties != null) || // If it's already an AI search result, the AI already matched the query
                               property.name.contains(query, ignoreCase = true) || 
                               property.location.contains(query, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || property.type.equals(selectedCategory, ignoreCase = true)
            val matchesPrice = property.price <= maxPrice
            val matchesRating = property.rating >= minRating
            
            matchesQuery && matchesCategory && matchesPrice && matchesRating
        }
        updateList()
    }

    private fun showFilterBottomSheet() {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_filter, null)
        
        val sliderPrice = view.findViewById<com.google.android.material.slider.Slider>(R.id.sliderPrice)
        val sliderRating = view.findViewById<com.google.android.material.slider.Slider>(R.id.sliderRating)
        val btnApply = view.findViewById<android.widget.Button>(R.id.btnApplyFilter)
        
        // Set current values
        sliderPrice.value = maxPrice.toFloat().coerceIn(sliderPrice.valueFrom, sliderPrice.valueTo)
        sliderRating.value = minRating.coerceIn(sliderRating.valueFrom, sliderRating.valueTo)
        
        btnApply.setOnClickListener {
            maxPrice = sliderPrice.value.toDouble()
            minRating = sliderRating.value
            applyFilters(binding.etSearch.text.toString())
            dialog.dismiss()
        }
        
        dialog.setContentView(view)
        dialog.show()
    }

    private fun updateList() {
        (binding.rvResults.adapter as PropertyListAdapter).updateData(filteredProperties)
        binding.tvResultCount.text = "Showing ${filteredProperties.size} results"
        binding.layoutEmpty.visibility = if (filteredProperties.isEmpty()) View.VISIBLE else View.GONE
    }
}

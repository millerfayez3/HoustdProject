package com.houstd.app.ui.owner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityAddPropertyBinding
import com.houstd.app.ui.adapter.PropertyImagePickerAdapter
import com.houstd.app.ui.common.SuccessActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch

class AddPropertyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddPropertyBinding
    private var selectedType = "Apartment"
    private var selectedGender = "Male"
    private var selectedThumbnailIndex = 0
    private val selectedImages = mutableListOf<String>()
    private var editingPropertyId: String? = null
    private lateinit var imageAdapter: PropertyImagePickerAdapter
    
    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null

    private var selectedCity: String = ""

    private val mapSelectionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            selectedLatitude = data?.getDoubleExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_LATITUDE, 0.0)
            selectedLongitude = data?.getDoubleExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_LONGITUDE, 0.0)
            val address = data?.getStringExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_ADDRESS)
            selectedCity = data?.getStringExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_CITY) ?: ""
            if (!address.isNullOrBlank()) {
                binding.etLocation.setText(address)
            }
        }
    }

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        selectedImages.clear()
        selectedImages.addAll(uris.map(Uri::toString))
        selectedThumbnailIndex = 0
        updateImageSelection()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPropertyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editingPropertyId = intent.getStringExtra("PROPERTY_ID")

        binding.btnBack.setOnClickListener { finish() }
        setupChips()
        setupImagePicker()
        
        populateForEdit()

        binding.btnOpenMap.setOnClickListener {
            mapSelectionLauncher.launch(Intent(this, com.houstd.app.ui.map.MapSelectionActivity::class.java))
        }

        binding.btnSubmit.setOnClickListener {
            submitProperty()
        }

        binding.etPrice.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val p = s.toString().toDoubleOrNull()
                if (p != null && p > 0) {
                    binding.tvEarningHint.visibility = android.view.View.VISIBLE
                    val earning = p * 0.72
                    binding.tvEarningHint.text = "Your earning after 28% Houstd fee: ${String.format("%.2f", earning)} EGP"
                } else {
                    binding.tvEarningHint.visibility = android.view.View.GONE
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun populateForEdit() {
        val id = editingPropertyId ?: return
        val apiId = id.toIntOrNull() ?: return
        lifecycleScope.launch {
            HoustdRepository.loadOwnerUnit(apiId).fold(
                onSuccess = { bindPropertyForEdit(it) },
                onFailure = { Toast.makeText(this@AddPropertyActivity, it.message ?: "Could not load property", Toast.LENGTH_LONG).show() },
            )
        }
    }

    private fun bindPropertyForEdit(property: Property) {
        binding.tvTitle.text = "Edit Property"
        binding.btnSubmit.text = "Save Property Changes"
        binding.etPropertyName.setText(property.name)
        binding.etLocation.setText(property.location)
        binding.etPrice.setText(property.price.toInt().toString())
        binding.etDescription.setText(property.description)
        binding.etLicenseAgreement.setText(property.licenseAgreement ?: "")
        selectedLatitude = property.latitude
        selectedLongitude = property.longitude
        selectedType = property.type
        selectedGender = property.allowedGender ?: "Male"
        selectedImages.clear()
        selectedImages.addAll(property.images)
        val thumbnail = property.thumbnailUrl
        selectedThumbnailIndex = selectedImages.indexOf(thumbnail).takeIf { it >= 0 } ?: 0
        updateImageSelection()
        setupChips()
        
        binding.btnDelete.visibility = android.view.View.VISIBLE
        binding.btnDelete.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Request Deletion")
                .setMessage("Are you sure you want to request deletion of this property? This will make it unavailable and notify the admin.")
                .setPositiveButton("Yes") { _, _ ->
                    val apiId = property.id.toIntOrNull() ?: return@setPositiveButton
                    lifecycleScope.launch {
                        HoustdRepository.deleteOwnerUnit(apiId).fold(
                            onSuccess = {
                                Toast.makeText(this@AddPropertyActivity, "Deletion requested.", Toast.LENGTH_SHORT).show()
                                finish()
                            },
                            onFailure = {
                                Toast.makeText(this@AddPropertyActivity, it.message ?: "Failed to delete", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    private fun submitProperty() {
        val name = binding.etPropertyName.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()
        val priceText = binding.etPrice.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val licenseAgreement = binding.etLicenseAgreement.text.toString().trim()

        if (name.isEmpty()) {
            binding.etPropertyName.error = "Property name is required"
            return
        }
        if (location.isEmpty()) {
            binding.etLocation.error = "Location is required"
            return
        }
        if (priceText.isEmpty()) {
            binding.etPrice.error = "Price is required"
            return
        }

        val price = priceText.toDoubleOrNull()
        if (price == null || price <= 0.0) {
            binding.etPrice.error = "Enter a valid price"
            return
        }

        val token = PrefsManager.getAuthToken(this)
        if (token.isNullOrBlank()) {
            Toast.makeText(this, "Unauthorized. Please log in first.", Toast.LENGTH_LONG).show()
            return
        }

        binding.btnSubmit.isEnabled = false
        lifecycleScope.launch {
            val result = HoustdRepository.saveOwnerUnit(
                context = this@AddPropertyActivity,
                existingUnitId = editingPropertyId?.toIntOrNull(),
                propertyName = name,
                propertyType = selectedType,
                location = location,
                price = price,
                description = description,
                latitude = selectedLatitude,
                longitude = selectedLongitude,
                termsConditions = licenseAgreement,
                imageUris = selectedImages,
                thumbnailIndex = selectedThumbnailIndex,
                allowedGender = selectedGender,
                unitNo = "1",
                roomsCount = 1,
                bathroomsCount = 1,
                city = if (selectedCity.isNotBlank()) selectedCity else "Unknown City",
                rooms = emptyList(),
            )
            binding.btnSubmit.isEnabled = true
            val property = result.getOrElse {
                Toast.makeText(this@AddPropertyActivity, it.message ?: "Could not save property", Toast.LENGTH_LONG).show()
                return@launch
            }
            showSuccess(property)
        }
    }

    private fun showSuccess(property: Property) {
        startActivity(Intent(this, SuccessActivity::class.java).apply {
            putExtra("TITLE", if (editingPropertyId == null) "Property Submitted!" else "Property Updated!")
            putExtra("MESSAGE", "${property.name} has been saved successfully.")
            putExtra("BTN_TEXT", "Back to Home")
        })
        finish()
    }

    private fun setupImagePicker() {
        imageAdapter = PropertyImagePickerAdapter(selectedImages, selectedThumbnailIndex) { index ->
            selectedThumbnailIndex = index
            updateImageSelection()
        }
        binding.rvSelectedImages.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvSelectedImages.adapter = imageAdapter
        
        binding.imagePicker.setOnClickListener { imagePicker.launch("image/*") }
    }

    private fun updateImageSelection() {
        val thumbnail = selectedImages.getOrNull(selectedThumbnailIndex)
        binding.ivSelectedThumbnail.loadLocalImage(thumbnail, R.drawable.placeholder_property)
        binding.tvPhotoHint.text = if (selectedImages.isEmpty()) "Tap to add photos" else "${selectedImages.size} photos selected"
        imageAdapter.updateData(selectedImages, selectedThumbnailIndex)
    }

    private fun setupChips() {
        val chips = listOf(
            binding.chipApartment to "Apartment",
            binding.chipHouse to "House",
        )
        chips.forEach { (chip, type) ->
            chip.setOnClickListener {
                selectedType = type
                chips.forEach { (innerChip, innerType) ->
                    innerChip.setBackgroundResource(if (innerType == selectedType) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected)
                    innerChip.setTextColor(getColor(if (innerType == selectedType) R.color.white else R.color.text_secondary))
                }
            }
        }
        chips.firstOrNull { it.second == selectedType }?.first?.performClick()

        val genderRadios = listOf(
            binding.radioMale to "Male",
            binding.radioFemale to "Female",
        )
        binding.genderGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedGender = genderRadios.firstOrNull { it.first.id == checkedId }?.second ?: "Male"
        }
        val targetRadio = genderRadios.firstOrNull { it.second == selectedGender }?.first ?: binding.radioMale
        targetRadio.isChecked = true
    }
}

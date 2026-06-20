package com.houstd.app.ui.owner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.data.remote.dto.RoomWizardDto
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityAddPropertyWizardBinding
import com.houstd.app.ui.adapter.PropertyImagePickerAdapter
import com.houstd.app.ui.common.SuccessActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch

class AddPropertyWizardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddPropertyWizardBinding
    private var currentStep = 0

    // State
    private var selectedType = "Apartment"
    private var selectedGender = "Male"
    private val selectedImages = mutableListOf<String>()
    private var selectedThumbnailIndex = 0
    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null
    
    private val rooms = mutableListOf<RoomWizardDto>()
    private val selectedUtilities = mutableListOf<Int>()
    
    private lateinit var imageAdapter: PropertyImagePickerAdapter

    // Dummy utilities for Step 3
    private val availableUtilities = listOf(
        1 to "WiFi", 2 to "Air Conditioning", 3 to "Heating", 
        4 to "Washing Machine", 5 to "TV", 6 to "Gym", 7 to "Pool"
    )

    private var selectedCity: String = ""

    private val mapSelectionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            selectedLatitude = data?.getDoubleExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_LATITUDE, 0.0)
            selectedLongitude = data?.getDoubleExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_LONGITUDE, 0.0)
            val address = data?.getStringExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_ADDRESS)
            selectedCity = data?.getStringExtra(com.houstd.app.ui.map.MapSelectionActivity.EXTRA_CITY) ?: ""
            if (!address.isNullOrBlank()) {
                binding.etStreet.setText(address)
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
        binding = ActivityAddPropertyWizardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener {
            if (currentStep > 0) {
                currentStep--
                updateStep()
            } else {
                finish()
            }
        }

        binding.btnNext.setOnClickListener {
            if (validateCurrentStep()) {
                if (currentStep < 3) {
                    currentStep++
                    updateStep()
                } else {
                    submitProperty()
                }
            }
        }
        
        val existingPropertyId = intent.getStringExtra("PROPERTY_ID")
        if (existingPropertyId != null) {
            binding.btnDelete.visibility = View.VISIBLE
            binding.btnDelete.setOnClickListener {
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Request Deletion")
                    .setMessage("Are you sure you want to request deletion of this property? This will make it unavailable and notify the admin.")
                    .setPositiveButton("Yes") { _, _ ->
                        val apiId = existingPropertyId.toIntOrNull() ?: return@setPositiveButton
                        lifecycleScope.launch {
                            HoustdRepository.deleteOwnerUnit(apiId).fold(
                                onSuccess = {
                                    Toast.makeText(this@AddPropertyWizardActivity, "Deletion requested.", Toast.LENGTH_SHORT).show()
                                    finish()
                                },
                                onFailure = {
                                    Toast.makeText(this@AddPropertyWizardActivity, it.message ?: "Failed to delete", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                    .setNegativeButton("No", null)
                    .show()
            }
        }
        
        binding.btnOpenMap.setOnClickListener {
            mapSelectionLauncher.launch(Intent(this, com.houstd.app.ui.map.MapSelectionActivity::class.java))
        }

        binding.etPrice.doAfterTextChanged {
            val price = it.toString().toDoubleOrNull() ?: 0.0
            val fee = price * 0.28
            val net = price - fee
            binding.tvFeeCalculation.text = String.format("Fee (28%%): %.2f EGP | Net: %.2f EGP", fee, net)
        }

        setupChips()
        setupImagePicker()
        populateUtilities()
        updateStep()
    }

    private fun updateStep() {
        binding.viewFlipper.displayedChild = currentStep
        binding.tvTitle.text = "Add Property - Step ${currentStep + 1} of 4"
        binding.btnNext.text = if (currentStep == 3) "Submit Property" else "Continue"

        if (currentStep == 1) {
            populateRooms()
        }
    }

    private fun validateCurrentStep(): Boolean {
        when (currentStep) {
            0 -> {
                if (binding.etArea.text.toString().trim().isEmpty()) {
                    binding.etArea.error = "Required"
                    return false
                }
                if (binding.etPrice.text.toString().trim().isEmpty()) {
                    binding.etPrice.error = "Required"
                    return false
                }
                val rCount = binding.etRoomsCount.text.toString().toIntOrNull() ?: 0
                if (rCount < 1) {
                    binding.etRoomsCount.error = "Must have at least 1 room"
                    return false
                }
            }
            1 -> {
                // Collect room configs from RecyclerView/LinearLayout
                rooms.clear()
                for (i in 0 until binding.roomsContainer.childCount) {
                    val view = binding.roomsContainer.getChildAt(i)
                    val tvBeds = view.findViewById<TextView>(R.id.tvBedsCount)
                    val chkAc = view.findViewById<CheckBox>(R.id.chkAc)
                    val beds = tvBeds.text.toString().toIntOrNull() ?: 1
                    rooms.add(RoomWizardDto(bedsCount = beds, hasAc = chkAc.isChecked))
                }
            }
            2 -> {
                selectedUtilities.clear()
                for (i in 0 until binding.utilitiesContainer.childCount) {
                    val view = binding.utilitiesContainer.getChildAt(i) as? CheckBox
                    if (view?.isChecked == true) {
                        val id = view.tag as? Int
                        if (id != null) selectedUtilities.add(id)
                    }
                }
            }
        }
        return true
    }

    private fun populateRooms() {
        val rCount = binding.etRoomsCount.text.toString().toIntOrNull() ?: 1
        binding.roomsContainer.removeAllViews()
        for (i in 1..rCount) {
            val view = layoutInflater.inflate(R.layout.item_room_config, binding.roomsContainer, false)
            val tvRoomTitle = view.findViewById<TextView>(R.id.tvRoomTitle)
            tvRoomTitle.text = "Room $i"
            
            val tvBeds = view.findViewById<TextView>(R.id.tvBedsCount)
            val btnMinus = view.findViewById<View>(R.id.btnMinusBed)
            val btnPlus = view.findViewById<View>(R.id.btnPlusBed)
            
            var beds = 1
            btnMinus.setOnClickListener {
                if (beds > 1) {
                    beds--
                    tvBeds.text = beds.toString()
                }
            }
            btnPlus.setOnClickListener {
                beds++
                tvBeds.text = beds.toString()
            }
            
            binding.roomsContainer.addView(view)
        }
    }

    private fun populateUtilities() {
        binding.utilitiesContainer.removeAllViews()
        for ((id, name) in availableUtilities) {
            val cb = CheckBox(this).apply {
                text = name
                tag = id
                setPadding(16, 16, 16, 16)
            }
            binding.utilitiesContainer.addView(cb)
        }
    }

    private fun setupChips() {
        val typeRadios = listOf(binding.radioApartment to "Apartment", binding.radioHouse to "House")
        binding.typeGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedType = typeRadios.firstOrNull { it.first.id == checkedId }?.second ?: "Apartment"
        }
        
        val genderRadios = listOf(binding.radioMale to "Male", binding.radioFemale to "Female")
        binding.genderGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedGender = genderRadios.firstOrNull { it.first.id == checkedId }?.second ?: "Male"
        }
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

    private fun submitProperty() {
        binding.btnNext.isEnabled = false
        val token = PrefsManager.getAuthToken(this)
        
        val desc = binding.etDescription.text.toString().trim()
        val area = binding.etArea.text.toString().trim()
        val street = binding.etStreet.text.toString().trim()
        val price = binding.etPrice.text.toString().toDoubleOrNull() ?: 0.0
        val buildingNo = binding.etBuilding.text.toString().trim()
        val floor = binding.etFloor.text.toString().toIntOrNull() ?: 1
        val roomsCount = binding.etRoomsCount.text.toString().toIntOrNull() ?: 1
        val bathroomsCount = binding.etBathrooms.text.toString().toIntOrNull() ?: 1
        val city = if (selectedCity.isNotBlank()) selectedCity else "Unknown City"

        if (token.isNullOrBlank()) {
            Toast.makeText(this, "Unauthorized. Please log in first.", Toast.LENGTH_LONG).show()
            binding.btnNext.isEnabled = true
            return
        }

        lifecycleScope.launch {
            val result = HoustdRepository.saveOwnerUnit(
                context = this@AddPropertyWizardActivity,
                existingUnitId = null,
                propertyName = area,
                propertyType = selectedType,
                location = street,
                price = price,
                description = desc,
                latitude = selectedLatitude,
                longitude = selectedLongitude,
                termsConditions = null,
                imageUris = selectedImages,
                thumbnailIndex = selectedThumbnailIndex,
                allowedGender = selectedGender,
                buildingNo = buildingNo,
                floor = floor,
                unitNo = "1", // Not collected in UI yet
                roomsCount = roomsCount,
                bathroomsCount = bathroomsCount,
                city = city,
                rooms = rooms,
                utilityIds = selectedUtilities
            )
            
            val property = result.getOrElse {
                Toast.makeText(this@AddPropertyWizardActivity, it.message ?: "Could not save property", Toast.LENGTH_LONG).show()
                binding.btnNext.isEnabled = true
                return@launch
            }
            showSuccess(property)
        }
    }

    private fun showSuccess(property: Property) {
        startActivity(Intent(this, SuccessActivity::class.java).apply {
            putExtra("TITLE", "Property Submitted!")
            putExtra("MESSAGE", "Your property has been saved successfully.")
            putExtra("BTN_TEXT", "Back to Home")
        })
        finish()
    }
}

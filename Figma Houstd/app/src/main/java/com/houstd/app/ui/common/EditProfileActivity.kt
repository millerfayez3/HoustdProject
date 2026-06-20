package com.houstd.app.ui.common

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.util.PrefsManager
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityEditProfileBinding
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding

    private var selectedPhotoUri: String? = null

    private val photoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        selectedPhotoUri = uri.toString()
        binding.ivAvatar.loadLocalImage(uri.toString(), R.drawable.placeholder_avatar)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userName = PrefsManager.getUserName(this)
        val userEmail = PrefsManager.getUserEmail(this)
        val userPhone = PrefsManager.getUserPhone(this)
        val avatarUri = PrefsManager.getProfileImage(this)

        binding.tvScreenTitle.text = "Profile Settings"
        binding.tvUserName.text = userName
        binding.tvUserEmail.text = userEmail
        binding.etName.setText(userName)
        binding.etPhone.setText(userPhone)
        binding.etEmail.setText(userEmail)
        binding.ivAvatar.loadLocalImage(avatarUri, R.drawable.placeholder_avatar)
        if (intent.getBooleanExtra("OPEN_PASSWORD", false)) {
            binding.etCurrentPassword.requestFocus()
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnEditAvatar.setOnClickListener { photoPicker.launch("image/*") }

        binding.btnUpdateProfile.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()

            if (name.isEmpty()) {
                binding.etName.error = "Name is required"
                return@setOnClickListener
            }
            if (phone.isEmpty()) {
                binding.etPhone.error = "Phone number is required"
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.etEmail.error = "Valid email is required"
                return@setOnClickListener
            }

            binding.btnUpdateProfile.isEnabled = false
            lifecycleScope.launch {
                val result = HoustdRepository.updateProfile(this@EditProfileActivity, name, email, phone, selectedPhotoUri)
                binding.btnUpdateProfile.isEnabled = true
                if (result.isSuccess) {
                    val user = result.getOrNull()
                    PrefsManager.setUserName(this@EditProfileActivity, user?.name ?: name)
                    PrefsManager.setUserEmail(this@EditProfileActivity, user?.email ?: email)
                    PrefsManager.setUserPhone(this@EditProfileActivity, user?.phone ?: phone)
                    user?.photo?.let { photoUrl ->
                        PrefsManager.setProfileImage(this@EditProfileActivity, photoUrl)
                    }
                    startActivity(Intent(this@EditProfileActivity, SuccessActivity::class.java).apply {
                        putExtra("TITLE", "Profile Updated!")
                        putExtra("MESSAGE", "Your profile changes have been saved successfully.")
                        putExtra("BTN_TEXT", "Back to Profile")
                    })
                    finish()
                } else {
                    Toast.makeText(this@EditProfileActivity, result.exceptionOrNull()?.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnUpdatePassword.setOnClickListener {
            val currentPassword = binding.etCurrentPassword.text.toString()
            val newPassword = binding.etNewPassword.text.toString()
            val confirmPassword = binding.etConfirmPassword.text.toString()

            if (currentPassword.isEmpty()) {
                binding.etCurrentPassword.error = "Current password is required"
                return@setOnClickListener
            }
            if (newPassword.length < 6) {
                binding.etNewPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }
            if (newPassword != confirmPassword) {
                binding.etConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }

            binding.btnUpdatePassword.isEnabled = false
            lifecycleScope.launch {
                val result = HoustdRepository.changePassword(currentPassword, newPassword)
                binding.btnUpdatePassword.isEnabled = true
                if (result.isSuccess) {
                    binding.etCurrentPassword.text?.clear()
                    binding.etNewPassword.text?.clear()
                    binding.etConfirmPassword.text?.clear()
                    Toast.makeText(this@EditProfileActivity, "Password updated successfully", Toast.LENGTH_SHORT).show()
                } else {
                    binding.etCurrentPassword.error = result.exceptionOrNull()?.message ?: "Current password is incorrect"
                }
            }
        }
    }
}

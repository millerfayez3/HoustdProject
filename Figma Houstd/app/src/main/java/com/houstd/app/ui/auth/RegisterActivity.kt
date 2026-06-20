package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.data.model.UserRole
import com.houstd.app.databinding.ActivityRegisterBinding
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import kotlinx.coroutines.launch
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var isPasswordVisible = false
    private var selectedRole: UserRole = UserRole.STUDENT
    private var isOcrRunning = false

    private var idFrontUri: android.net.Uri? = null
    private var idBackUri: android.net.Uri? = null

    private val pickIdFront = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            idFrontUri = it
            binding.ivIdFront.setImageURI(it)
            runOcrOnId(it)
        }
    }

    private fun runOcrOnId(uri: android.net.Uri) {
        if (isOcrRunning) return
        isOcrRunning = true
        binding.btnUploadIdFront.isEnabled = false
        Toast.makeText(this, "Scanning ID...", Toast.LENGTH_SHORT).show()
        
        lifecycleScope.launch {
            val result = HoustdRepository.scanOcrDocument(this@RegisterActivity, uri.toString())
            isOcrRunning = false
            binding.btnUploadIdFront.isEnabled = true
            
            result.onSuccess { text ->
                if (text.isNotBlank()) {
                    Toast.makeText(this@RegisterActivity, "OCR Verified: Text Extracted!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@RegisterActivity, "OCR could not read text clearly.", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(this@RegisterActivity, "OCR Failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private val pickIdBack = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            idBackUri = it
            binding.ivIdBack.setImageURI(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        setupTabs()
        setupPasswordToggle()
        setupSignature()
        
        binding.btnUploadIdFront.setOnClickListener { pickIdFront.launch("image/*") }
        binding.btnUploadIdBack.setOnClickListener { pickIdBack.launch("image/*") }

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.tvTerms.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Terms and Conditions")
                .setMessage(
                    "By creating an account, you agree to use Houstd responsibly and provide accurate information during registration and booking.",
                )
                .setPositiveButton("Close", null)
                .show()
        }
    }

    private fun setupTabs() {
        binding.tabStudent.setOnClickListener { selectTab(UserRole.STUDENT) }
        binding.tabOwner.setOnClickListener   { selectTab(UserRole.OWNER)   }
        selectTab(UserRole.STUDENT)
    }

    private fun selectTab(role: UserRole) {
        selectedRole = role
        val on  = R.drawable.bg_tab_selected; val off = android.R.color.transparent
        val onC = getColor(R.color.primary_green); val offC = getColor(R.color.tab_unselected_text)
        if (role == UserRole.STUDENT) {
            binding.tabStudent.setBackgroundResource(on);  binding.tabStudent.setTextColor(onC)
            binding.tabOwner.setBackgroundResource(off);   binding.tabOwner.setTextColor(offC)
            binding.layoutOwnerSignature.visibility = View.GONE
        } else {
            binding.tabOwner.setBackgroundResource(on);    binding.tabOwner.setTextColor(onC)
            binding.tabStudent.setBackgroundResource(off); binding.tabStudent.setTextColor(offC)
            binding.layoutOwnerSignature.visibility = View.VISIBLE
        }
    }

    private fun setupPasswordToggle() {
        binding.ibTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            binding.etPassword.inputType = if (isPasswordVisible)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.ibTogglePassword.setImageResource(
                if (isPasswordVisible) R.drawable.ic_eye_on else R.drawable.ic_eye_off
            )
            binding.etPassword.setSelection(binding.etPassword.text.length)
        }
    }

    private fun setupSignature() {
        binding.tvClearOwnerSignature.setOnClickListener {
            binding.ownerSignatureView.clear()
        }
    }

    private fun attemptRegister() {
        val name     = binding.etFullName.text.toString().trim()
        val email    = binding.etEmail.text.toString().trim()
        val phone    = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val gender   = if (binding.rbMale.isChecked) "male" else "female"

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 8) {
            Toast.makeText(this, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnRegister.isEnabled = false
        lifecycleScope.launch {
            var signaturePath: String? = null
            var idFrontPath: String? = null
            var idBackPath: String? = null

            if (selectedRole == UserRole.OWNER) {
                if (binding.ownerSignatureView.isEmpty) {
                    Toast.makeText(this@RegisterActivity, "Please provide your signature", Toast.LENGTH_SHORT).show()
                    binding.btnRegister.isEnabled = true
                    return@launch
                }
                if (idFrontUri == null || idBackUri == null) {
                    Toast.makeText(this@RegisterActivity, "Please provide front and back ID images", Toast.LENGTH_SHORT).show()
                    binding.btnRegister.isEnabled = true
                    return@launch
                }

                val sigBitmap = binding.ownerSignatureView.getSignatureBitmap()
                val sigFile = java.io.File(filesDir, "owner_sig_${System.currentTimeMillis()}.png")
                java.io.FileOutputStream(sigFile).use { out ->
                    sigBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                }
                signaturePath = sigFile.absolutePath

                val frontFile = java.io.File(filesDir, "id_front_${System.currentTimeMillis()}.png")
                contentResolver.openInputStream(idFrontUri!!)?.use { input ->
                    frontFile.outputStream().use { output -> input.copyTo(output) }
                }
                idFrontPath = frontFile.absolutePath

                val backFile = java.io.File(filesDir, "id_back_${System.currentTimeMillis()}.png")
                contentResolver.openInputStream(idBackUri!!)?.use { input ->
                    backFile.outputStream().use { output -> input.copyTo(output) }
                }
                idBackPath = backFile.absolutePath
            }

            val result = HoustdRepository.register(
                this@RegisterActivity, selectedRole, name, email, phone, password, gender,
                signatureUri = signaturePath,
                idFrontUri = idFrontPath,
                idBackUri = idBackPath
            )
            binding.btnRegister.isEnabled = true
            result.onFailure {
                Toast.makeText(this@RegisterActivity, it.message ?: "Registration failed", Toast.LENGTH_LONG).show()
                return@launch
            }
            startActivity(Intent(this@RegisterActivity, OtpActivity::class.java).apply {
                putExtra("EMAIL", email)
                putExtra("ROLE", selectedRole.name)
            })
        }
    }
}

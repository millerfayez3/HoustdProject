package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.houstd.app.R
import com.houstd.app.data.model.UserRole
import com.houstd.app.databinding.ActivitySignInBinding
import com.houstd.app.ui.admin.AdminDashboardActivity
import com.houstd.app.ui.owner.OwnerHomeActivity
import com.houstd.app.ui.student.StudentHomeActivity
import com.houstd.app.util.PrefsManager
import com.houstd.app.util.BiometricHelper
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import kotlinx.coroutines.launch

class SignInActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignInBinding
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignInBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPasswordToggle()
        setupClickListeners()
    }

    // ── Password toggle ───────────────────────────────────────────────────────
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

    // ── Click listeners ───────────────────────────────────────────────────────
    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener    { attemptLogin() }
        binding.tvForgotPassword.setOnClickListener { 
            startActivity(Intent(this, ResetPasswordActivity::class.java))
        }
        binding.tvRegister.setOnClickListener  {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.btnHawya.setOnClickListener {
            android.widget.Toast.makeText(this, "Coming Soon!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // ── Login logic ───────────────────────────────────────────────────────────
    private fun attemptLogin() {
        val email    = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        if (email.isEmpty())                             { showError("Please enter your email."); return }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showError("Invalid email format."); return }
        if (password.isEmpty())                          { showError("Please enter your password."); return }

        clearError()
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            val result = HoustdRepository.login(this@SignInActivity, email, password)
            binding.btnLogin.isEnabled = true
            val user = result.getOrElse { err ->
                showError(err.message ?: "Login failed")
                return@launch
            }

            val dest = when (user.role) {
                "admin" -> AdminDashboardActivity::class.java
                "owner" -> OwnerHomeActivity::class.java
                else -> StudentHomeActivity::class.java
            }

            if (BiometricHelper.isBiometricAvailable(this@SignInActivity)) {
                showBiometricEnableDialog(dest)
            } else {
                proceedToHome(dest)
            }
        }
    }

    private fun showBiometricEnableDialog(dest: Class<*>) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Enable Biometric Login")
            .setMessage("Would you like to use fingerprint or face recognition to unlock the app next time?")
            .setPositiveButton("Enable") { _, _ ->
                PrefsManager.setBiometricEnabled(this, true)
                proceedToHome(dest)
            }
            .setNegativeButton("Maybe later") { _, _ ->
                PrefsManager.setBiometricEnabled(this, false)
                proceedToHome(dest)
            }
            .setCancelable(false)
            .show()
    }

    private fun proceedToHome(dest: Class<*>) {
        val intent = Intent(this, dest).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("USER_NAME", PrefsManager.getUserName(this@SignInActivity))
            putExtra("USER_EMAIL", PrefsManager.getUserEmail(this@SignInActivity))
            putExtra("USER_ROLE", PrefsManager.getUserRole(this@SignInActivity))
        }
        startActivity(intent)
        finish()
    }

    private fun showError(msg: String) {
        binding.tvError.text       = msg
        binding.tvError.visibility = View.VISIBLE
    }

    private fun clearError() {
        binding.tvError.text       = ""
        binding.tvError.visibility = View.GONE
    }
}

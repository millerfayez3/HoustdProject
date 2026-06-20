package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityNewPasswordBinding
import kotlinx.coroutines.launch

class NewPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val email = intent.getStringExtra("EMAIL") ?: ""

        binding.btnSubmit.setOnClickListener {
            val otp = binding.etOtp.text.toString().trim()
            val newPass = binding.etNewPassword.text.toString()

            if (otp.length != 6) {
                Toast.makeText(this, "Enter 6-digit OTP", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPass.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnSubmit.isEnabled = false
            lifecycleScope.launch {
                val res = HoustdRepository.resetPassword(email, otp, newPass)
                binding.btnSubmit.isEnabled = true
                res.onSuccess {
                    Toast.makeText(this@NewPasswordActivity, "Password reset successfully!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@NewPasswordActivity, SignInActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                }.onFailure {
                    Toast.makeText(this@NewPasswordActivity, it.message ?: "Failed to reset password", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

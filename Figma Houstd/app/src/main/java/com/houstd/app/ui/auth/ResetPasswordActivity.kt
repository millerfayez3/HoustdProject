package com.houstd.app.ui.auth

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.databinding.ActivityResetPasswordBinding
import kotlinx.coroutines.launch

class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnReset.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            binding.btnReset.isEnabled = false
            lifecycleScope.launch {
                val res = com.houstd.app.data.repository.HoustdRepository.forgotPassword(email)
                binding.btnReset.isEnabled = true
                res.onSuccess {
                    Toast.makeText(this@ResetPasswordActivity, "OTP sent to $email", Toast.LENGTH_LONG).show()
                    startActivity(android.content.Intent(this@ResetPasswordActivity, NewPasswordActivity::class.java).apply {
                        putExtra("EMAIL", email)
                    })
                    finish()
                }.onFailure {
                    Toast.makeText(this@ResetPasswordActivity, it.message ?: "Failed to send OTP", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

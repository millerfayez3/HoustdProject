package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnNext.setOnClickListener { goToSignIn() }
        binding.tvSkip.setOnClickListener  { goToSignIn() }
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun goToSignIn() {
        startActivity(Intent(this, SignInActivity::class.java))
        finish()
    }
}

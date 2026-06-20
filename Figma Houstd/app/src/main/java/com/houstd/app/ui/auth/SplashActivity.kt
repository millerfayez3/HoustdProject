package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.databinding.ActivitySplashBinding
import com.houstd.app.util.PrefsManager
import com.houstd.app.util.BiometricHelper
import com.houstd.app.ui.student.StudentHomeActivity
import com.houstd.app.ui.owner.OwnerHomeActivity
import com.houstd.app.ui.admin.AdminDashboardActivity
import android.widget.Toast

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)


        Handler(Looper.getMainLooper()).postDelayed({
            checkSession()
        }, 1500)
    }

    private fun checkSession() {
        if (PrefsManager.isLoggedIn(this)) {
            if (PrefsManager.isBiometricEnabled(this) && BiometricHelper.isBiometricAvailable(this)) {
                showBiometricLock()
            } else {
                navigateToHome()
            }
        } else {
            if (PrefsManager.isOnboardingDone(this)) {
                startActivity(Intent(this, SignInActivity::class.java))
            } else {
                startActivity(Intent(this, OnboardingActivity::class.java))
            }
            finish()
        }
    }

    private fun showBiometricLock() {
        BiometricHelper.showBiometricPrompt(
            activity = this,
            onSuccess = {
                navigateToHome()
            },
            onError = { error ->
                Toast.makeText(this, "Authentication error: $error", Toast.LENGTH_SHORT).show()
                // If error, maybe fall back to password or just stay here
            },
            onFailed = {
                Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun navigateToHome() {
        val role = PrefsManager.getUserRole(this)
        val name = PrefsManager.getUserName(this)
        val email = PrefsManager.getUserEmail(this)
        
        val intent = when (role) {
            "owner" -> Intent(this, OwnerHomeActivity::class.java)
            "admin" -> Intent(this, AdminDashboardActivity::class.java)
            else -> Intent(this, StudentHomeActivity::class.java)
        }
        
        intent.apply {
            putExtra("USER_NAME", name)
            putExtra("USER_EMAIL", email)
            putExtra("USER_ROLE", role)
        }
        
        startActivity(intent)
        finish()
    }

}

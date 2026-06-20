package com.houstd.app.ui.owner

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.houstd.app.R
import com.houstd.app.databinding.ActivityOwnerHomeBinding
import com.houstd.app.ui.owner.fragment.OwnerChatInboxFragment
import com.houstd.app.ui.owner.fragment.OwnerHomeFragment
import com.houstd.app.ui.owner.fragment.OwnerRequestsFragment
import com.houstd.app.ui.owner.fragment.OwnerReviewsFragment
import com.houstd.app.ui.owner.fragment.OwnerProfileFragment
import com.houstd.app.util.PrefsManager
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import com.houstd.app.worker.NotificationWorker

class OwnerHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOwnerHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOwnerHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userName = intent.getStringExtra("USER_NAME")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserName(this).ifBlank { "Owner" }
        val userEmail = intent.getStringExtra("USER_EMAIL")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserEmail(this)

        loadFragment(OwnerHomeFragment.newInstance(userName))

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home -> OwnerHomeFragment.newInstance(userName)
                R.id.nav_requests -> OwnerRequestsFragment()
                R.id.nav_add -> {
                    startActivity(Intent(this, AddPropertyWizardActivity::class.java))
                    return@setOnItemSelectedListener false
                }
                R.id.nav_profile -> OwnerProfileFragment()
                R.id.nav_more -> OwnerChatInboxFragment()
                else -> OwnerHomeFragment.newInstance(userName)
            }
            loadFragment(fragment)
            true
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        setupNotificationWorker()
    }

    private fun setupNotificationWorker() {
        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "chat_notifications",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToProfile() {
        binding.bottomNav.selectedItemId = R.id.nav_profile
    }

    override fun onBackPressed() {
        if (binding.bottomNav.selectedItemId != R.id.nav_home) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        } else {
            super.onBackPressed()
        }
    }
}

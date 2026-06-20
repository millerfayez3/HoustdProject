package com.houstd.app.ui.admin

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.houstd.app.R
import com.houstd.app.databinding.ActivityAdminDashboardBinding
import com.houstd.app.ui.admin.fragment.*
import com.houstd.app.ui.chat.AdminChatInboxFragment
import com.houstd.app.util.PrefsManager
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import com.houstd.app.worker.NotificationWorker

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Admin profile details are loaded dynamically from PrefsManager

        loadFragment(AdminOverviewFragment())

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_dashboard -> AdminOverviewFragment()
                R.id.nav_users     -> AdminUsersFragment()
                R.id.nav_requests  -> AdminRequestsFragment()
                R.id.nav_properties-> AdminPropertiesFragment()
                R.id.nav_more      -> AdminChatInboxFragment()
                else               -> AdminOverviewFragment()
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
        loadFragment(AdminProfileFragment())
    }

    fun navigateToUsers() {
        binding.bottomNav.selectedItemId = R.id.nav_users
    }

    fun navigateToRequests() {
        binding.bottomNav.selectedItemId = R.id.nav_requests
    }

    fun navigateToProperties() {
        binding.bottomNav.selectedItemId = R.id.nav_properties
    }

    override fun onBackPressed() {
        if (binding.bottomNav.selectedItemId != R.id.nav_dashboard) {
            binding.bottomNav.selectedItemId = R.id.nav_dashboard
        } else {
            super.onBackPressed()
        }
    }
}

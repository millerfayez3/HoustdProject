package com.houstd.app.ui.student

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import com.houstd.app.R
import com.houstd.app.databinding.ActivityStudentHomeBinding
import com.houstd.app.ui.student.fragment.*
import com.houstd.app.util.PrefsManager
import com.houstd.app.worker.NotificationWorker

class StudentHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userName = intent.getStringExtra("USER_NAME")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserName(this).ifBlank { "Student" }
        val userEmail = intent.getStringExtra("USER_EMAIL")?.takeIf { it.isNotBlank() }
            ?: PrefsManager.getUserEmail(this)

        setupNotificationWorker()

        // Default fragment
        loadFragment(StudentHomeFragment.newInstance(userName))

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home      -> StudentHomeFragment.newInstance(userName)
                R.id.nav_profile   -> StudentProfileFragment.newInstance(userName, userEmail)
                R.id.nav_booking   -> MyBookingFragment(userName)
                R.id.nav_favorites -> FavoritesFragment.newInstance(userName)
                else               -> StudentHomeFragment.newInstance(userName)
            }
            loadFragment(fragment)
            true
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToProfile() {
        binding.bottomNav.selectedItemId = R.id.nav_profile
    }

    fun navigateToBookings() {
        binding.bottomNav.selectedItemId = R.id.nav_booking
    }

    override fun onBackPressed() {
        if (binding.bottomNav.selectedItemId != R.id.nav_home) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        } else {
            super.onBackPressed()
        }
    }

    private fun setupNotificationWorker() {
        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "chat_notifications",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}

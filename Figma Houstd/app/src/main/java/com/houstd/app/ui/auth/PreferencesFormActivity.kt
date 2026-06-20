package com.houstd.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityPreferencesFormBinding
import com.houstd.app.ui.student.StudentHomeActivity
import kotlinx.coroutines.launch

class PreferencesFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesFormBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPreferencesFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSubmit.setOnClickListener { submitPreferences() }
        binding.btnSkip.setOnClickListener { goToHome() }
    }

    private fun submitPreferences() {
        val prefs = mutableListOf<String>()
        if (binding.cbNearCollege.isChecked) prefs.add("near_college")
        if (binding.cbStudyWell.isChecked) prefs.add("study_well")
        if (binding.cbInTown.isChecked) prefs.add("in_town")
        if (binding.cbCheap.isChecked) prefs.add("cheap")

        binding.btnSubmit.isEnabled = false
        lifecycleScope.launch {
            val result = HoustdRepository.updatePreferences(this@PreferencesFormActivity, prefs)
            binding.btnSubmit.isEnabled = true
            result.onSuccess {
                Toast.makeText(this@PreferencesFormActivity, "Preferences saved!", Toast.LENGTH_SHORT).show()
                goToHome()
            }.onFailure {
                Toast.makeText(this@PreferencesFormActivity, "Failed to save preferences", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun goToHome() {
        startActivity(Intent(this, StudentHomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
    }
}

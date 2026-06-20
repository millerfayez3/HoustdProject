package com.houstd.app.ui.student.booking

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivityAgreementBinding
import com.houstd.app.ui.common.loadLocalImage

class AgreementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAgreementBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAgreementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val propertyId = intent.getStringExtra("PROPERTY_ID").orEmpty()
        val displayName = intent.getStringExtra("PROPERTY_NAME") ?: "Unit $propertyId"
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()
        val imageUrl = intent.getStringExtra("IMAGE_URL")
        binding.ivPropertyImage.loadLocalImage(imageUrl, com.houstd.app.R.drawable.placeholder_property)
        binding.tvUnitNo.text = displayName ?: "N/A"

        try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val start = sdf.parse(startDate)
            val end = sdf.parse(endDate)
            if (start != null && end != null) {
                val calStart = java.util.Calendar.getInstance().apply { time = start }
                val calEnd = java.util.Calendar.getInstance().apply { time = end }
                val diffYear = calEnd.get(java.util.Calendar.YEAR) - calStart.get(java.util.Calendar.YEAR)
                var diffMonth = diffYear * 12 + calEnd.get(java.util.Calendar.MONTH) - calStart.get(java.util.Calendar.MONTH)
                if (diffMonth < 1) diffMonth = 1
                binding.tvLeaseTerm.text = "$diffMonth Months"
            }
        } catch (e: Exception) {
            binding.tvLeaseTerm.text = "N/A"
        }

        val termsExtra = intent.getStringExtra("TERMS")

        if (!termsExtra.isNullOrBlank()) {
            binding.tvAgreementText.text = termsExtra
        } else {
            binding.tvAgreementText.text = "Terms and Conditions:\n1. The tenant must maintain the room in good condition.\n2. Rent must be paid in advance by the start of each term.\n3. Utilities are subject to fair usage policies."
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnClose.setOnClickListener { finish() }

        binding.btnContinue.setOnClickListener {
            if (binding.cbAgree.isChecked) {
                startActivity(Intent(this, SignatureActivity::class.java).apply {
                    putExtra("PROPERTY_ID", propertyId)
                    putExtra("PROPERTY_NAME", displayName)
                    putExtra("PROPERTY_PRICE", intent.getDoubleExtra("PROPERTY_PRICE", 0.0))
                    putExtra("ROOM_ID", roomId)
                    putExtra("BED_ID", bedId)
                    putExtra("START_DATE", startDate)
                    putExtra("END_DATE", endDate)
                    putExtra("TERMS", termsExtra)
                })
            } else {
                Toast.makeText(this, "Please read and agree to the terms first", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

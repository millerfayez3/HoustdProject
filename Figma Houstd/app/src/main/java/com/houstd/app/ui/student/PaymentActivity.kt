package com.houstd.app.ui.student

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.R
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityPaymentBinding
import kotlinx.coroutines.launch

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private var selectedMethod = "E-Wallet"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val propertyId = intent.getStringExtra("PROPERTY_ID").orEmpty()
        val propertyName = intent.getStringExtra("PROPERTY_NAME")
        val propertyPriceExtra = intent.getDoubleExtra("PROPERTY_PRICE", 0.0)
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()
        val signatureDone = intent.getBooleanExtra("SIGNATURE_DONE", false)
        val signatureUri = intent.getStringExtra("SIGNATURE_URI")
        val idFrontUri = intent.getStringExtra("ID_FRONT_URI")
        val idBackUri = intent.getStringExtra("ID_BACK_URI")

        binding.btnBack.setOnClickListener { finish() }

        if (signatureDone) {
            binding.layoutContractStatus.visibility = android.view.View.VISIBLE
        }

        val displayName = propertyName ?: "Your booking"
        val displayPrice = propertyPriceExtra

        binding.tvPropertyName.text = displayName
        binding.tvPropertyLocation.text = "Egypt"
        binding.tvAmount.text = "EGP ${displayPrice.toInt()}"

        binding.methodWallet.setOnClickListener { selectMethod("E-Wallet") }
        binding.methodInstapay.setOnClickListener { selectMethod("InstaPay") }
        selectMethod(selectedMethod)

        binding.btnConfirmPayment.setOnClickListener {
            val unitId = propertyId.toIntOrNull()
            if (unitId == null || roomId < 0 || bedId < 0 || startDate.isBlank() || endDate.isBlank()) {
                Toast.makeText(this, "Invalid booking data", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            startActivity(Intent(this@PaymentActivity, PaymentProofActivity::class.java).apply {
                putExtra("PROPERTY_ID", propertyId)
                putExtra("PROPERTY_NAME", displayName)
                putExtra("PROPERTY_PRICE", propertyPriceExtra)
                putExtra("ROOM_ID", roomId)
                putExtra("BED_ID", bedId)
                putExtra("START_DATE", startDate)
                putExtra("END_DATE", endDate)
                putExtra("SIGNATURE_URI", signatureUri)
                putExtra("ID_FRONT_URI", idFrontUri)
                putExtra("ID_BACK_URI", idBackUri)
                putExtra("PAYMENT_METHOD", selectedMethod)
            })
            finish()
        }
    }

    private fun selectMethod(method: String) {
        selectedMethod = method
        val selectedBg = R.drawable.bg_property_card_selected
        val normalBg = R.drawable.bg_card
        binding.methodWallet.setBackgroundResource(if (method == "E-Wallet") selectedBg else normalBg)
        binding.methodInstapay.setBackgroundResource(if (method == "InstaPay") selectedBg else normalBg)
        binding.tvSelectedMethod.text = method
    }
}

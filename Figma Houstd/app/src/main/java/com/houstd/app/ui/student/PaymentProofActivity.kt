package com.houstd.app.ui.student

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.databinding.ActivityPaymentProofBinding
import com.houstd.app.ui.common.SuccessActivity
import com.houstd.app.ui.common.loadLocalImage
import android.net.Uri
import android.app.ProgressDialog
import com.houstd.app.util.OcrHelper
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.houstd.app.data.repository.HoustdRepository

class PaymentProofActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentProofBinding
    private var selectedProofUri: String? = null

    private val screenshotPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        selectedProofUri = uri.toString()
        binding.ivProofPreview.loadLocalImage(selectedProofUri, R.drawable.placeholder_property)
        binding.tvProofStatus.text = "Screenshot selected and ready to send."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentProofBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val propertyId = intent.getStringExtra("PROPERTY_ID").orEmpty()
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()
        val signatureUri = intent.getStringExtra("SIGNATURE_URI")
        val idFrontUri = intent.getStringExtra("ID_FRONT_URI")
        val idBackUri = intent.getStringExtra("ID_BACK_URI")
        val paymentMethod = intent.getStringExtra("PAYMENT_METHOD") ?: "E-Wallet"

        val propertyName = intent.getStringExtra("PROPERTY_NAME") ?: "your booking"

        binding.tvPropertyName.text = propertyName
        binding.btnBack.setOnClickListener { finish() }
        binding.btnChooseScreenshot.setOnClickListener { screenshotPicker.launch("image/*") }

        binding.btnSendProof.setOnClickListener {
            val proof = selectedProofUri
            if (proof.isNullOrBlank()) {
                Toast.makeText(this, "Choose the payment screenshot first.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            val unitId = propertyId.toIntOrNull()
            if (unitId == null || roomId < 0 || bedId < 0 || startDate.isBlank() || endDate.isBlank()) {
                Toast.makeText(this, "Invalid booking data", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val progress = ProgressDialog(this).apply {
                setMessage("Validating Payment Receipt...")
                setCancelable(false)
                show()
            }

            lifecycleScope.launch {
                val text = OcrHelper.recognizeText(this@PaymentProofActivity, Uri.parse(proof))
                if (!text.contains("01552891488")) {
                    progress.dismiss()
                    Toast.makeText(this@PaymentProofActivity, "Invalid Receipt: Must be sent to 01552891488", Toast.LENGTH_LONG).show()
                    return@launch
                }
                
                progress.setMessage("Creating Booking...")
                val bookingResult = HoustdRepository.createStudentBooking(
                    context = this@PaymentProofActivity,
                    unitId = unitId,
                    roomId = roomId,
                    bedId = bedId,
                    startDate = startDate,
                    endDate = endDate,
                    signatureUri = signatureUri,
                    idFrontUri = idFrontUri,
                    idBackUri = idBackUri,
                )
                val booking = bookingResult.getOrElse { err ->
                    progress.dismiss()
                    Toast.makeText(this@PaymentProofActivity, err.message ?: "Booking failed", Toast.LENGTH_LONG).show()
                    return@launch
                }
                
                if (!signatureUri.isNullOrBlank()) {
                    com.houstd.app.util.PrefsManager.setUserSignature(this@PaymentProofActivity, signatureUri)
                }
                if (!idFrontUri.isNullOrBlank()) {
                    com.houstd.app.util.PrefsManager.setUserIdFront(this@PaymentProofActivity, idFrontUri)
                }
                if (!idBackUri.isNullOrBlank()) {
                    com.houstd.app.util.PrefsManager.setUserIdBack(this@PaymentProofActivity, idBackUri)
                }

                val bookingIdInt = booking.id.toIntOrNull()
                if (bookingIdInt == null) {
                    progress.dismiss()
                    Toast.makeText(this@PaymentProofActivity, "Booking created, but payment could not be recorded.", Toast.LENGTH_LONG).show()
                    return@launch
                }

                progress.setMessage("Recording Payment...")
                val paymentResult = HoustdRepository.payForStudentBooking(
                    bookingId = bookingIdInt,
                    paymentMethod = paymentMethod,
                )
                val paidBooking = paymentResult.getOrElse { err ->
                    progress.dismiss()
                    Toast.makeText(this@PaymentProofActivity, err.message ?: "Payment failed", Toast.LENGTH_LONG).show()
                    return@launch
                }

                progress.dismiss()
                startActivity(Intent(this@PaymentProofActivity, SuccessActivity::class.java).apply {
                    putExtra("TITLE", "Booking & Payment Proof Sent!")
                    putExtra("MESSAGE", "The owner can now review your request and screenshot for $propertyName.")
                    putExtra("BTN_TEXT", "Continue")
                })
                finish()
            }
        }
    }
}

package com.houstd.app.ui.student.booking

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivitySignatureBinding
import com.houstd.app.ui.student.PaymentActivity
import java.io.File
import java.io.FileOutputStream
import com.houstd.app.util.PrefsManager
import com.houstd.app.ui.common.loadNetworkImage

class SignatureActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignatureBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignatureBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val propertyId = intent.getStringExtra("PROPERTY_ID")
        val propertyName = intent.getStringExtra("PROPERTY_NAME")
        val propertyPrice = intent.getDoubleExtra("PROPERTY_PRICE", 0.0)
        val termsExtra = intent.getStringExtra("TERMS")
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnClose.setOnClickListener { finish() }

        binding.tvClearSignature.setOnClickListener {
            binding.signatureView.clear()
            binding.signatureView.visibility = View.VISIBLE
            binding.ivExistingSignature.visibility = View.GONE
        }

        val existingSignature = PrefsManager.getUserSignature(this)
        var useExisting = false
        if (existingSignature.isNotBlank()) {
            useExisting = true
            binding.signatureView.visibility = View.GONE
            binding.ivExistingSignature.visibility = View.VISIBLE
            binding.ivExistingSignature.loadNetworkImage(existingSignature)
            binding.tvClearSignature.visibility = View.GONE
        }

        binding.tvFullAgreement.setOnClickListener {
            finish() // Goes back to AgreementActivity
        }

        binding.btnConfirmSignature.setOnClickListener {
            if (!useExisting && binding.ivExistingSignature.visibility == View.GONE && binding.signatureView.isEmpty) {
                Toast.makeText(this, "Please provide your signature", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!binding.cbLegalConsent.isChecked) {
                Toast.makeText(this, "Please confirm the legal consent", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val signatureUriToPass: String
            if (binding.ivExistingSignature.visibility == View.VISIBLE && useExisting) {
                signatureUriToPass = existingSignature
            } else {
                val signatureBitmap = binding.signatureView.getSignatureBitmap()
                val signatureFile = File(filesDir, "sig_${System.currentTimeMillis()}.png")
                FileOutputStream(signatureFile).use { out ->
                    signatureBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                signatureUriToPass = signatureFile.absolutePath
            }
            
            startActivity(Intent(this, IDUploadActivity::class.java).apply {
                putExtra("PROPERTY_ID", propertyId)
                putExtra("PROPERTY_NAME", propertyName)
                putExtra("PROPERTY_PRICE", propertyPrice)
                putExtra("ROOM_ID", roomId)
                putExtra("BED_ID", bedId)
                putExtra("START_DATE", startDate)
                putExtra("END_DATE", endDate)
                putExtra("TERMS", termsExtra)
                putExtra("SIGNATURE_DONE", true)
                putExtra("SIGNATURE_URI", signatureUriToPass)
            })
            finish()
        }
    }
}

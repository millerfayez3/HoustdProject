package com.houstd.app.ui.student.booking

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivityIdUploadBinding
import com.houstd.app.ui.student.PaymentActivity
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.ui.common.loadNetworkImage
import com.houstd.app.R

import android.app.ProgressDialog
import com.houstd.app.util.OcrHelper
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class IDUploadActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIdUploadBinding
    private var idFrontUri: String? = null
    private var idBackUri: String? = null

    private val frontPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            idFrontUri = it.toString()
            binding.ivIdFront.visibility = View.VISIBLE
            binding.layoutUploadFront.visibility = View.GONE
            binding.ivIdFront.loadLocalImage(idFrontUri, R.drawable.placeholder_property)
        }
    }

    private val backPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            idBackUri = it.toString()
            binding.ivIdBack.visibility = View.VISIBLE
            binding.layoutUploadBack.visibility = View.GONE
            binding.ivIdBack.loadLocalImage(idBackUri, R.drawable.placeholder_property)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityIdUploadBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val propertyId = intent.getStringExtra("PROPERTY_ID")
        val propertyName = intent.getStringExtra("PROPERTY_NAME")
        val propertyPrice = intent.getDoubleExtra("PROPERTY_PRICE", 0.0)
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()
        val signatureUri = intent.getStringExtra("SIGNATURE_URI")

        binding.btnBack.setOnClickListener { finish() }
        binding.btnClose.setOnClickListener { finish() }

        val existingFront = com.houstd.app.util.PrefsManager.getUserIdFront(this)
        val existingBack = com.houstd.app.util.PrefsManager.getUserIdBack(this)
        var useExistingFront = false
        var useExistingBack = false

        if (existingFront.isNotBlank()) {
            useExistingFront = true
            idFrontUri = existingFront
            binding.ivIdFront.visibility = View.VISIBLE
            binding.layoutUploadFront.visibility = View.GONE
            binding.ivIdFront.loadNetworkImage(existingFront, R.drawable.placeholder_property)
            binding.cardIdFront.isClickable = false
        } else {
            binding.cardIdFront.setOnClickListener { frontPicker.launch("image/*") }
        }

        if (existingBack.isNotBlank()) {
            useExistingBack = true
            idBackUri = existingBack
            binding.ivIdBack.visibility = View.VISIBLE
            binding.layoutUploadBack.visibility = View.GONE
            binding.ivIdBack.loadNetworkImage(existingBack, R.drawable.placeholder_property)
            binding.cardIdBack.isClickable = false
        } else {
            binding.cardIdBack.setOnClickListener { backPicker.launch("image/*") }
        }

        binding.btnContinueToPayment.setOnClickListener {
            if (idFrontUri == null || idBackUri == null) {
                Toast.makeText(this, "Please upload both front and back of your ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val progress = ProgressDialog(this).apply {
                setMessage("Validating ID Document...")
                setCancelable(false)
                show()
            }

            lifecycleScope.launch {
                if (!useExistingFront) {
                    val frontText = OcrHelper.recognizeText(this@IDUploadActivity, Uri.parse(idFrontUri))
                    if (!frontText.contains("بطاقة", ignoreCase = true) && !frontText.contains("تحقيق", ignoreCase = true) && !frontText.contains("شخصية", ignoreCase = true)) {
                        progress.dismiss()
                        Toast.makeText(this@IDUploadActivity, "Invalid ID Front: Could not find 'بطاقة تحقيق شخصية'", Toast.LENGTH_LONG).show()
                        return@launch
                    }
                }

                if (!useExistingBack) {
                    val backText = OcrHelper.recognizeText(this@IDUploadActivity, Uri.parse(idBackUri))
                    if (!backText.contains("سارية", ignoreCase = true) && !backText.contains("البطاقة", ignoreCase = true) && !backText.contains("حتى", ignoreCase = true)) {
                        progress.dismiss()
                        Toast.makeText(this@IDUploadActivity, "Invalid ID Back: Could not find 'سارية حتى'", Toast.LENGTH_LONG).show()
                        return@launch
                    }
                }

                progress.dismiss()
                startActivity(Intent(this@IDUploadActivity, ContractViewActivity::class.java).apply {
                    putExtra("PROPERTY_ID", propertyId)
                    putExtra("PROPERTY_NAME", propertyName)
                    putExtra("PROPERTY_PRICE", propertyPrice)
                    putExtra("ROOM_ID", roomId)
                    putExtra("BED_ID", bedId)
                    putExtra("START_DATE", startDate)
                    putExtra("END_DATE", endDate)
                    putExtra("SIGNATURE_URI", signatureUri)
                    putExtra("ID_FRONT_URI", idFrontUri)
                    putExtra("ID_BACK_URI", idBackUri)
                    putExtra("FLOW_CONTINUE", true)
                })
                finish()
            }
        }
    }
}

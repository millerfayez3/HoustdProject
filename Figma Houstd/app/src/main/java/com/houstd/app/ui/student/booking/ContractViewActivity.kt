package com.houstd.app.ui.student.booking

import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivityContractViewBinding
import java.text.SimpleDateFormat
import java.util.*
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.ui.common.loadNetworkImage
import com.houstd.app.R

class ContractViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContractViewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContractViewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val propertyId = intent.getStringExtra("PROPERTY_ID").orEmpty()
        val propertyName = intent.getStringExtra("PROPERTY_NAME")
        val propertyPrice = intent.getDoubleExtra("PROPERTY_PRICE", 0.0)
        val roomId = intent.getIntExtra("ROOM_ID", -1)
        val bedId = intent.getIntExtra("BED_ID", -1)
        val startDate = intent.getStringExtra("START_DATE").orEmpty()
        val endDate = intent.getStringExtra("END_DATE").orEmpty()
        val signatureUri = intent.getStringExtra("SIGNATURE_URI")
        val idFrontUri = intent.getStringExtra("ID_FRONT_URI")
        val idBackUri = intent.getStringExtra("ID_BACK_URI")
        val isFlowContinue = intent.getBooleanExtra("FLOW_CONTINUE", false)
        
        val unit = com.houstd.app.data.repository.HoustdRepository.lastLoadedStudentUnit()
        val finalPropName = propertyName ?: (if (unit?.id?.toString() == propertyId) unit.title else "Unit $propertyId")
        binding.tvPropertyTitle.text = "Property: $finalPropName"
        
        var durationText = "Duration: To Be Determined"
        try {
            if (startDate.isNotBlank() && endDate.isNotBlank()) {
                val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val start = format.parse(startDate)
                val end = format.parse(endDate)
                if (start != null && end != null) {
                    val diff = end.time - start.time
                    val days = diff / (1000L * 60 * 60 * 24)
                    val months = Math.max(1, (days / 30).toInt())
                    durationText = "$months month(s) (From $startDate to $endDate)"
                }
            }
        } catch (e: Exception) {
            // Ignore
        }

        val ownerTerms = if (unit?.id?.toString() == propertyId && !unit.termsConditions.isNullOrBlank()) {
            unit.termsConditions
        } else {
            "Standard Housing License: This unit is for residential use only. Quiet hours are from 10 PM to 7 AM. Rent includes water and electricity."
        }
        
        val address = unit?.address?.takeIf { it.isNotBlank() } ?: "Egypt"
        val priceStr = String.format(Locale.getDefault(), "%,.2f", propertyPrice)

        val professionalContract = """
            RESIDENTIAL LEASE AGREEMENT
            
            This Residential Lease Agreement ("Agreement") is made and entered into on this day between the Lessor (Owner) and the Lessee (Student).
            
            1. PREMISES
            The Lessor hereby agrees to lease to the Lessee, and the Lessee agrees to lease from the Lessor, the premises identified as:
            Property: $finalPropName
            Location: $address
            
            2. LEASE TERM
            $durationText
            
            3. RENT AND PAYMENTS
            The Lessee agrees to pay the designated rent amount of EGP $priceStr. Payments must be made in a timely manner as specified by the platform's payment schedule.
            
            4. TERMS AND CONDITIONS (OWNER SPECIFICATIONS)
            $ownerTerms
            
            5. GOVERNING LAW
            This Agreement shall be governed by and construed in accordance with the laws of the Arab Republic of Egypt.
            
            IN WITNESS WHEREOF, the parties have executed this Agreement digitally via the HousTd Platform as of the date first above written.
        """.trimIndent()

        binding.tvAgreementText.text = professionalContract

        binding.tvDate.text = "Date: ${SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())}"

        if (signatureUri != null) {
            if (signatureUri.startsWith("http")) {
                binding.ivStudentSignature.loadNetworkImage(signatureUri)
            } else {
                val bitmap = BitmapFactory.decodeFile(signatureUri)
                binding.ivStudentSignature.setImageBitmap(bitmap)
            }
        }
        
        unit?.ownerSignature?.takeIf { it.isNotBlank() }?.let { ownerSig ->
            if (ownerSig.startsWith("http")) {
                binding.ivOwnerSignature.loadNetworkImage(ownerSig)
            } else {
                binding.ivOwnerSignature.loadLocalImage(ownerSig, R.drawable.placeholder_property)
            }
        }
        
        // Load ID Images
        idFrontUri?.let { 
            if (it.startsWith("http")) binding.ivIdFront.loadNetworkImage(it, R.drawable.placeholder_property)
            else binding.ivIdFront.loadLocalImage(it, R.drawable.placeholder_property) 
        }
        idBackUri?.let { 
            if (it.startsWith("http")) binding.ivIdBack.loadNetworkImage(it, R.drawable.placeholder_property)
            else binding.ivIdBack.loadLocalImage(it, R.drawable.placeholder_property) 
        }

        if (isFlowContinue) {
            binding.btnContinueToPayment.visibility = android.view.View.VISIBLE
            binding.btnDone.visibility = android.view.View.GONE
        }

        binding.btnDownload.setOnClickListener {
            saveContractToDownloads()
        }

        binding.btnContinueToPayment.setOnClickListener {
            startActivity(android.content.Intent(this, com.houstd.app.ui.student.PaymentActivity::class.java).apply {
                putExtra("PROPERTY_ID", propertyId)
                putExtra("PROPERTY_NAME", propertyName)
                putExtra("PROPERTY_PRICE", propertyPrice)
                putExtra("ROOM_ID", roomId)
                putExtra("BED_ID", bedId)
                putExtra("START_DATE", startDate)
                putExtra("END_DATE", endDate)
                putExtra("SIGNATURE_DONE", true)
                putExtra("SIGNATURE_URI", signatureUri)
                putExtra("ID_FRONT_URI", idFrontUri)
                putExtra("ID_BACK_URI", idBackUri)
            })
            finish()
        }

        binding.btnDone.setOnClickListener {
            finish()
        }
    }

    private fun saveContractToDownloads() {
        try {
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val fileName = "Houstd_Contract_${System.currentTimeMillis()}.pdf"
            val file = java.io.File(downloadsDir, fileName)
            
            val view = binding.contractPaper
            val width = view.width
            val height = view.height
            
            if (width == 0 || height == 0) {
                Toast.makeText(this, "Please wait for the contract to fully load", Toast.LENGTH_SHORT).show()
                return
            }
            
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val bgDrawable = view.background
            if (bgDrawable != null) {
                bgDrawable.draw(canvas)
            } else {
                canvas.drawColor(android.graphics.Color.WHITE)
            }
            view.draw(canvas)
            
            val document = android.graphics.pdf.PdfDocument()
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(width, height, 1).create()
            val page = document.startPage(pageInfo)
            
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            document.finishPage(page)
            
            java.io.FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            document.close()
            
            Toast.makeText(this, "Professional PDF saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to save PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}

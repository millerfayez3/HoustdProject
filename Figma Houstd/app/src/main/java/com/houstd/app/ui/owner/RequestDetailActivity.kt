package com.houstd.app.ui.owner

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch
import com.houstd.app.data.model.User
import com.houstd.app.data.model.UserRole
import com.houstd.app.data.model.RequestStatus
import com.houstd.app.databinding.ActivityRequestDetailBinding
import com.houstd.app.ui.chat.ChatHostActivity
import androidx.appcompat.app.AlertDialog
import android.widget.ImageView
import com.houstd.app.ui.common.loadLocalImage
import com.houstd.app.R

class RequestDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRequestDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRequestDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val requestId = intent.getStringExtra("REQUEST_ID").orEmpty()
        val openAs = intent.getStringExtra("OPEN_AS") ?: "owner"

        binding.btnBack.setOnClickListener { finish() }

        lifecycleScope.launch {
            var request = HoustdRepository.cachedBooking(requestId)
            if (request == null) {
                val result = when (openAs) {
                    "owner" -> HoustdRepository.loadOwnerRequests()
                    "admin" -> HoustdRepository.loadAdminBookings()
                    else -> HoustdRepository.loadStudentBookings()
                }
                request = result.getOrNull()?.firstOrNull { it.id == requestId }
            }

            if (request != null) {
                bindRequest(request, openAs, requestId)
            } else {
                android.widget.Toast.makeText(this@RequestDetailActivity, "Request not found.", android.widget.Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    private fun bindRequest(request: com.houstd.app.data.model.BookingRequest, openAs: String, requestId: String) {
        binding.tvPropertyName.text = request.property.name
        binding.tvPropertyMeta.text = "${request.property.type} · ${request.property.location}"
        binding.tvStudentName.text = "Student: ${request.student.name}"
        binding.tvOwnerName.text = "Owner: ${request.property.ownerName.takeIf { it.isNotBlank() } ?: request.property.ownerId}"
        binding.tvBookingDate.text = "Date: ${request.bookingDate}"
        binding.tvPaymentMethod.text = "Payment: ${request.paymentMethod ?: "E-Wallet"}"
        binding.tvPaymentProof.text = if (request.transactionId.isNullOrBlank()) {
            "Payment proof: Waiting for screenshot / E-Wallet transfer"
        } else {
            "Payment proof: Screenshot uploaded by student (Txn ID: ${request.transactionId})"
        }
        binding.tvStatus.text = request.status.name.lowercase().replaceFirstChar { it.uppercase() }

        if (!request.signatureUri.isNullOrBlank()) {
            binding.tvViewSignature.visibility = View.VISIBLE
            binding.tvViewSignature.setOnClickListener {
                showImageDialog("Digitally Signed License", request.signatureUri)
            }
        }

        if (!request.idFrontUri.isNullOrBlank()) {
            binding.tvViewIdFront.visibility = View.VISIBLE
            binding.tvViewIdFront.setOnClickListener {
                showImageDialog("Student ID Front", request.idFrontUri)
            }
        }

        if (!request.idBackUri.isNullOrBlank()) {
            binding.tvViewIdBack.visibility = View.VISIBLE
            binding.tvViewIdBack.setOnClickListener {
                showImageDialog("Student ID Back", request.idBackUri)
            }
        }

        val ownerMode = openAs == "owner"
        val adminMode = openAs == "admin"
        val studentMode = openAs == "student"
        
        binding.btnSecondary.visibility = if (ownerMode || adminMode || studentMode) View.VISIBLE else View.GONE
        binding.btnPrimary.text = when {
            ownerMode -> "Accept and chat with student"
            adminMode -> "Manage Support Chat"
            else -> "Open chat with owner"
        }
        
        if (adminMode) {
            binding.btnSecondary.text = "Reject Request"
        } else if (ownerMode) {
            binding.btnSecondary.text = "Reject Request"
        } else if (studentMode) {
            binding.btnSecondary.text = "Cancel Booking"
            if (request.status != RequestStatus.PENDING) {
                binding.btnSecondary.visibility = View.GONE
            }
        }

        if (ownerMode || adminMode || studentMode) {
            binding.btnSecondary.setOnClickListener {
                lifecycleScope.launch {
                    val idInt = requestId.toIntOrNull()
                    if (idInt != null) {
                        if (adminMode) HoustdRepository.adminSetBookingStatus(idInt, "REJECTED")
                        else if (ownerMode) HoustdRepository.ownerSetBookingStatus(idInt, "REJECTED")
                        else if (studentMode) HoustdRepository.cancelStudentBooking(idInt)
                    }
                    finish()
                }
            }
        }

        binding.btnPrimary.setOnClickListener {
            val currentUser = currentUserForChat()
            val ownerIdForThread = request.property.ownerId
            if (ownerIdForThread.isBlank()) {
                android.widget.Toast.makeText(this, "Owner information not available for chat.", android.widget.Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            lifecycleScope.launch {
                if (adminMode) {
                    val targetPeerId = request.student.id.toIntOrNull()
                    if (targetPeerId == null) {
                        android.widget.Toast.makeText(this@RequestDetailActivity, "Invalid student ID", android.widget.Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val threadResult = HoustdRepository.startDirectChat(targetPeerId)
                    threadResult.onSuccess { threadId ->
                        startActivity(Intent(this@RequestDetailActivity, ChatHostActivity::class.java).apply {
                            putExtra("ROLE", "admin")
                            putExtra("USER_NAME", currentUser.name)
                            putExtra("THREAD_ID", threadId)
                            putExtra("CHAT_TITLE", request.student.name)
                            putExtra("CHAT_SUBTITLE", "Support: ${request.property.name}")
                            putExtra("PEER_ID", request.student.id)
                            putExtra("PEER_ROLE", "STUDENT")
                        })
                        finish()
                    }.onFailure { err ->
                        android.widget.Toast.makeText(this@RequestDetailActivity, "Could not open chat: ${err.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val targetPeerId = if (ownerMode) {
                    request.student.id.toIntOrNull()
                } else {
                    ownerIdForThread.toIntOrNull()
                }

                if (targetPeerId == null) {
                    android.widget.Toast.makeText(this@RequestDetailActivity, "User is from mock data, please use a real account to chat.", android.widget.Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val threadResult = HoustdRepository.startDirectChat(targetPeerId)
                threadResult.onSuccess { threadId ->
                    if (ownerMode) {
                        requestId.toIntOrNull()?.let { HoustdRepository.ownerSetBookingStatus(it, "APPROVED") }
                        
                        startActivity(Intent(this@RequestDetailActivity, ChatHostActivity::class.java).apply {
                            putExtra("ROLE", currentUser.role.name.lowercase())
                            putExtra("USER_NAME", currentUser.name)
                            putExtra("THREAD_ID", threadId)
                            putExtra("CHAT_TITLE", request.student.name)
                            putExtra("CHAT_SUBTITLE", request.property.name)
                            putExtra("PEER_ID", targetPeerId)
                            putExtra("PEER_ROLE", request.student.role.name)
                        })
                    } else {
                        val peerName = request.property.ownerName.takeIf { it.isNotBlank() } ?: "Property owner"
                        startActivity(Intent(this@RequestDetailActivity, ChatHostActivity::class.java).apply {
                            putExtra("ROLE", currentUser.role.name.lowercase())
                            putExtra("USER_NAME", currentUser.name)
                            putExtra("THREAD_ID", threadId)
                            putExtra("CHAT_TITLE", peerName)
                            putExtra("CHAT_SUBTITLE", request.property.name)
                            putExtra("PEER_ID", targetPeerId)
                            putExtra("PEER_ROLE", "OWNER")
                        })
                    }
                    finish()
                }.onFailure {
                    android.widget.Toast.makeText(this@RequestDetailActivity, "Could not open chat: ${it.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun currentUserForChat(): User {
        return User(
            id = PrefsManager.getUserId(this).toString(),
            name = PrefsManager.getUserName(this),
            email = PrefsManager.getUserEmail(this),
            phone = PrefsManager.getUserPhone(this),
            role = when (PrefsManager.getUserRole(this)) {
                "owner" -> UserRole.OWNER
                "admin" -> UserRole.ADMIN
                else -> UserRole.STUDENT
            },
        )
    }

    private fun showImageDialog(title: String, uri: String) {
        val imageView = ImageView(this)
        imageView.setPadding(32, 32, 32, 32)
        imageView.loadLocalImage(uri, R.drawable.placeholder_property)
        
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(imageView)
            .setPositiveButton("Close", null)
            .show()
    }
}

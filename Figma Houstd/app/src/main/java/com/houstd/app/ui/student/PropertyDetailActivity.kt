package com.houstd.app.ui.student

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.houstd.app.R
import com.houstd.app.data.model.Property
import com.houstd.app.data.model.Review
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityPropertyDetailBinding
import com.houstd.app.ui.adapter.ReviewAdapter
import com.houstd.app.ui.chat.ChatHostActivity
import com.houstd.app.util.PrefsManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class PropertyDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPropertyDetailBinding
    private var property: Property? = null
    private var propertyId: String = ""
    private var allImages: List<String> = emptyList()
    private var currentImageIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPropertyDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        propertyId = intent.getStringExtra("PROPERTY_ID").orEmpty()
        binding.btnBack.setOnClickListener { finish() }

        val openAs = intent.getStringExtra("OPEN_AS")

        val token = PrefsManager.getAuthToken(this)
        val id = propertyId.toIntOrNull()
        if (!token.isNullOrBlank() && id != null) {
            lifecycleScope.launch {
                val result = if (openAs == "admin") {
                    HoustdRepository.loadAdminUnit(id)
                } else {
                    HoustdRepository.loadStudentUnit(id)
                }
                property = result.getOrElse { err ->
                    Toast.makeText(this@PropertyDetailActivity, err.message ?: "Load failed", Toast.LENGTH_LONG).show()
                    null
                }
                property?.let {
                    bindProperty(it)
                }
            }
        } else {
            Toast.makeText(this, "Property not found or unauthorized", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun bindProperty(p: Property) {
        binding.tvPropertyName.text = p.name
        binding.tvRating.text = p.rating.toString()
        binding.tvLocation.text = "${p.location}, Egypt"
        binding.tvPriceBadge.text = "EGP ${p.price.toInt()}/month"
        binding.tvTypeBadge.text = p.type
        binding.tvBeds.text = "${p.beds} Beds"
        binding.tvRooms.text = if (p.roomsWithAc > 0) "${p.rooms} Rooms (${p.roomsWithAc} with AC)" else "${p.rooms} Rooms"
        binding.tvBaths.text = "${p.baths} Baths"
        binding.tvDescription.text = p.description.ifBlank { "No description provided." }

        binding.tvAllowedGender.text = p.allowedGender?.replaceFirstChar { it.uppercase() } ?: "Male"

        if (p.utilities.isNotEmpty()) {
            binding.tvUtilities.text = p.utilities.joinToString(", ")
        } else {
            binding.tvUtilities.text = "No utilities specified."
        }

        binding.tvPrice.text = "${p.price.toInt()} EGP / Month"

        // ── Image loading ───────────────────────────────────────────────
        val imageUrls = mutableListOf<String>()
        if (p.images.isNotEmpty()) {
            imageUrls.addAll(p.images)
        } else if (!p.thumbnailUrl.isNullOrBlank()) {
            imageUrls.add(p.thumbnailUrl)
        }
        allImages = imageUrls

        Log.d("HOUSTD_IMG", "=== Property ${p.id} ===")
        Log.d("HOUSTD_IMG", "images count=${allImages.size}")
        allImages.forEachIndexed { i, url -> Log.d("HOUSTD_IMG", "  [$i] $url") }

        if (allImages.isNotEmpty()) {
            loadHeroImage(0)

            // Show thumbnail strip if multiple images
            if (allImages.size > 1) {
                binding.rvThumbnails.visibility = View.VISIBLE
                binding.tvImageCounter.visibility = View.VISIBLE
                binding.tvImageCounter.text = "1 / ${allImages.size}"
                binding.rvThumbnails.adapter = ThumbnailAdapter(allImages) { index ->
                    currentImageIndex = index
                    loadHeroImage(index)
                    binding.tvImageCounter.text = "${index + 1} / ${allImages.size}"
                }
            }
        } else {
            // No images — show placeholder
            binding.ivHeroImage.setImageResource(R.drawable.placeholder_property)
        }

        // ── Owner ───────────────────────────────────────────────────────
        binding.tvOwnerName.text = p.ownerName.ifBlank { "Owner" }

        loadReviews(propertyId)

        // ── Favorite ────────────────────────────────────────────────────
        var isFavorite = p.isFavorite
        updateFavoriteIcon(isFavorite)
        binding.btnFavorite.setOnClickListener {
            isFavorite = !isFavorite
            updateFavoriteIcon(isFavorite)
            lifecycleScope.launch {
                try {
                    val res = HoustdRepository.toggleFavorite(propertyId.toInt())
                    res.onSuccess {
                        Toast.makeText(this@PropertyDetailActivity, it, Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        isFavorite = !isFavorite
                        updateFavoriteIcon(isFavorite)
                        Toast.makeText(this@PropertyDetailActivity, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    isFavorite = !isFavorite
                    updateFavoriteIcon(isFavorite)
                    Toast.makeText(this@PropertyDetailActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // ── Contact ─────────────────────────────────────────────────────
        binding.btnContactUs.setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+201552891488")))
        }

        binding.btnChatOwner.setOnClickListener {
            val o = p.ownerId.toIntOrNull()
            if (o == null) {
                Toast.makeText(this@PropertyDetailActivity, "Owner ID not available on mock data, please use a real account.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.btnChatOwner.isEnabled = false
            lifecycleScope.launch {
                val result = HoustdRepository.startDirectChat(o)
                result.onSuccess { threadId ->
                    startActivity(Intent(this@PropertyDetailActivity, ChatHostActivity::class.java).apply {
                        putExtra("CHAT_MODE", "direct")
                        putExtra("THREAD_ID", threadId)
                        val ownerTitle = if (p.ownerName.isNotBlank()) p.ownerName else "Owner"
                        putExtra("CHAT_TITLE", ownerTitle)
                        putExtra("CHAT_SUBTITLE", "Property owner")
                        putExtra("PEER_ID", o)
                    })
                }.onFailure {
                    Toast.makeText(this@PropertyDetailActivity, "Could not open chat", Toast.LENGTH_SHORT).show()
                }
                binding.btnChatOwner.isEnabled = true
            }
        }

        // ── Actions ─────────────────────────────────────────────────────
        val openAs = intent.getStringExtra("OPEN_AS")
        if (openAs == "admin") {
            binding.btnBookNow.visibility = View.GONE
            binding.adminActionContainer.visibility = View.VISIBLE
            binding.btnLeaveReview.visibility = View.GONE

            if (p.deleteRequested) {
                binding.btnApprove.text = "Approve Deletion"
                binding.btnReject.text = "Reject Deletion"

                binding.btnApprove.setOnClickListener {
                    binding.btnApprove.isEnabled = false
                    lifecycleScope.launch {
                        val res = HoustdRepository.handleAdminDeletionRequest(p.id.toInt(), "APPROVED")
                        if (res.isSuccess) {
                            Toast.makeText(this@PropertyDetailActivity, "Deletion Approved", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@PropertyDetailActivity, "Failed to approve", Toast.LENGTH_SHORT).show()
                            binding.btnApprove.isEnabled = true
                        }
                    }
                }

                binding.btnReject.setOnClickListener {
                    binding.btnReject.isEnabled = false
                    lifecycleScope.launch {
                        val res = HoustdRepository.handleAdminDeletionRequest(p.id.toInt(), "REJECTED")
                        if (res.isSuccess) {
                            Toast.makeText(this@PropertyDetailActivity, "Deletion Rejected", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@PropertyDetailActivity, "Failed to reject", Toast.LENGTH_SHORT).show()
                            binding.btnReject.isEnabled = true
                        }
                    }
                }
            } else {
                binding.btnApprove.text = "Approve"
                binding.btnReject.text = "Reject"
                
                binding.btnApprove.setOnClickListener {
                    binding.btnApprove.isEnabled = false
                    lifecycleScope.launch {
                        val res = HoustdRepository.updateAdminUnitStatus(p.id.toInt(), "APPROVED")
                        if (res.isSuccess) {
                            Toast.makeText(this@PropertyDetailActivity, "Property Approved", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@PropertyDetailActivity, "Failed to approve", Toast.LENGTH_SHORT).show()
                            binding.btnApprove.isEnabled = true
                        }
                    }
                }

                binding.btnReject.setOnClickListener {
                    binding.btnReject.isEnabled = false
                    lifecycleScope.launch {
                        val res = HoustdRepository.updateAdminUnitStatus(p.id.toInt(), "REJECTED")
                        if (res.isSuccess) {
                            Toast.makeText(this@PropertyDetailActivity, "Property Rejected", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@PropertyDetailActivity, "Failed to reject", Toast.LENGTH_SHORT).show()
                            binding.btnReject.isEnabled = true
                        }
                    }
                }
            }
        } else {
            binding.btnBookNow.visibility = View.VISIBLE
            binding.adminActionContainer.visibility = View.GONE
            binding.btnLeaveReview.visibility = View.VISIBLE

            binding.btnBookNow.setOnClickListener {
                val userGender = PrefsManager.getUserGender(this).lowercase()
                val propGender = p.allowedGender?.lowercase()

                if (propGender != null && propGender != userGender) {
                    val targetGenderMsg = if (propGender == "male") "males" else "females"
                    AlertDialog.Builder(this)
                        .setTitle("Action Denied")
                        .setMessage("Action denied. This property is only for $targetGenderMsg.")
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                binding.btnBookNow.isEnabled = false
                lifecycleScope.launch {
                    val res = HoustdRepository.loadStudentBookings()
                    binding.btnBookNow.isEnabled = true
                    if (res.isSuccess) {
                        val activeBooking = res.getOrNull()?.find { it.status == com.houstd.app.data.model.RequestStatus.PENDING || it.status == com.houstd.app.data.model.RequestStatus.APPROVED }
                        if (activeBooking != null) {
                            val isSameProperty = activeBooking.property.id == p.id.toString()
                            val msg = if (isSameProperty) {
                                "You have already registered for this property."
                            } else {
                                "You already have an active booking. A student can only book one bed at a time."
                            }
                            
                            AlertDialog.Builder(this@PropertyDetailActivity)
                                .setTitle("Booking Denied")
                                .setMessage(msg)
                                .setPositiveButton("OK", null)
                                .show()
                            return@launch
                        }
                    }

                    val slot = resolveBookingSlot()
                    if (slot == null) {
                        Toast.makeText(this@PropertyDetailActivity, "No available bed found for this unit.", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    val c = Calendar.getInstance()
                    DatePickerDialog(this@PropertyDetailActivity, { _, sy, sm, sd ->
                        val start = String.format(Locale.US, "%04d-%02d-%02d", sy, sm + 1, sd)

                        val ec = Calendar.getInstance()
                        ec.add(Calendar.MONTH, 6)
                        DatePickerDialog(this@PropertyDetailActivity, { _, ey, em, ed ->
                            val end = String.format(Locale.US, "%04d-%02d-%02d", ey, em + 1, ed)

                            val (roomId, bedId, _, _) = slot
                            startActivity(Intent(this@PropertyDetailActivity, com.houstd.app.ui.student.booking.AgreementActivity::class.java).apply {
                                putExtra("PROPERTY_ID", p.id)
                                putExtra("PROPERTY_NAME", p.name)
                                putExtra("PROPERTY_PRICE", p.price)
                                putExtra("TERMS", p.termsConditions)
                                putExtra("ROOM_ID", roomId)
                                putExtra("BED_ID", bedId)
                                putExtra("START_DATE", start)
                                putExtra("END_DATE", end)
                                val thumb = if (p.images.isNotEmpty()) p.images[0] else p.thumbnailUrl
                                putExtra("IMAGE_URL", thumb)
                            })
                        }, ec.get(Calendar.YEAR), ec.get(Calendar.MONTH), ec.get(Calendar.DAY_OF_MONTH)).show()
                    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                }
            }



            binding.btnLeaveReview.setOnClickListener {
                showLeaveReviewDialog(propertyId)
            }
        }
    }

    private fun loadHeroImage(index: Int) {
        val url = allImages.getOrNull(index) ?: return
        Log.d("HOUSTD_IMG", "Loading hero image: $url")
        Glide.with(this)
            .load(url)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.placeholder_property)
            .error(R.drawable.placeholder_property)
            .centerCrop()
            .into(binding.ivHeroImage)
    }

    // ─── Thumbnail adapter (inner) ──────────────────────────────────────
    private class ThumbnailAdapter(
        private val images: List<String>,
        private val onClick: (Int) -> Unit
    ) : RecyclerView.Adapter<ThumbnailAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val iv: ImageView = view.findViewById(R.id.ivThumb)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_thumbnail, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            Glide.with(holder.iv.context)
                .load(images[position])
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop()
                .into(holder.iv)
            holder.itemView.setOnClickListener { onClick(position) }
        }

        override fun getItemCount(): Int = images.size
    }

    // ─── Booking slot resolution ────────────────────────────────────────
    private data class Slot(val roomId: Int, val bedId: Int, val start: String, val end: String)

    private fun resolveBookingSlot(): Slot? {
        val unit = HoustdRepository.lastLoadedStudentUnit()
        val rooms = unit?.rooms
        if (!rooms.isNullOrEmpty()) {
            rooms.forEach { room ->
                room.beds.orEmpty().forEach { bed ->
                    if (bed.status == "available") {
                        return Slot(room.id, bed.id, defaultStartDate(), defaultEndDate())
                    }
                }
            }
            return null
        }
        if (PrefsManager.getAuthToken(this).isNullOrBlank()) {
            return Slot(-1, -1, defaultStartDate(), defaultEndDate())
        }
        return null
    }

    private fun defaultStartDate(): String {
        val c = Calendar.getInstance()
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun defaultEndDate(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.MONTH, 6)
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun loadReviews(propertyId: String) {
        val reviews = property?.reviews ?: emptyList()
        binding.rvReviews.adapter = ReviewAdapter(reviews)
    }

    private fun showLeaveReviewDialog(propertyId: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_leave_review, null)
        val etComment = dialogView.findViewById<TextInputEditText>(R.id.etComment)
        val ratingBar = dialogView.findViewById<android.widget.RatingBar>(R.id.ratingBar)

        MaterialAlertDialogBuilder(this)
            .setTitle("Leave a Review")
            .setView(dialogView)
            .setPositiveButton("Submit") { _, _ ->
                val comment = etComment.text.toString()
                val rating = ratingBar.rating
                if (comment.isNotBlank()) {
                    lifecycleScope.launch {
                        val result = HoustdRepository.rateStudentUnit(propertyId.toInt(), rating.toInt(), comment)
                        result.onSuccess { dto ->
                            val newReview = Review(
                                id = dto.id.toString(),
                                propertyId = propertyId,
                                userId = (dto.userId ?: 0).toString(),
                                userName = PrefsManager.getUserName(this@PropertyDetailActivity),
                                rating = rating,
                                comment = comment,
                                date = "Just now",
                            )
                            property = property?.let { prop ->
                                val updatedReviews = prop.reviews.toMutableList().apply { add(0, newReview) }
                                val newRating = updatedReviews.map { it.rating }.average().toFloat()
                                prop.copy(reviews = updatedReviews, rating = newRating)
                            }
                            property?.let { bindProperty(it) }
                            Toast.makeText(this@PropertyDetailActivity, "Thank you for your review!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(this@PropertyDetailActivity, "Failed to submit: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateFavoriteIcon(isFavorite: Boolean) {
        binding.btnFavorite.setImageResource(if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart)
        if (isFavorite) {
            binding.btnFavorite.setColorFilter(androidx.core.content.ContextCompat.getColor(this, android.R.color.holo_red_dark), android.graphics.PorterDuff.Mode.SRC_IN)
        } else {
            binding.btnFavorite.clearColorFilter()
        }
    }
}

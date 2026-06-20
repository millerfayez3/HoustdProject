package com.houstd.app.ui.student

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.databinding.ActivityTransactionHistoryBinding
import kotlinx.coroutines.launch
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.widget.EditText
import android.widget.LinearLayout
import com.houstd.app.data.model.RequestStatus

class TransactionHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionHistoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.rvTransactions.layoutManager = LinearLayoutManager(this)

        loadTransactions()
    }

    private fun loadTransactions() {
        lifecycleScope.launch {
            try {
                val res = HoustdRepository.loadStudentBookings()
                res.onSuccess { bookings ->
                    val adapter = TransactionAdapter(bookings, onPayClick = { booking ->
                        showPaymentDialog(booking.id.toInt(), booking.totalPayment)
                    }, onRateClick = { booking ->
                        showRateDialog(booking.property.id.toInt())
                    })
                    binding.rvTransactions.adapter = adapter
                }.onFailure {
                    Toast.makeText(this@TransactionHistoryActivity, it.message ?: "Failed to load", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TransactionHistoryActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showPaymentDialog(bookingId: Int, amount: Double) {
        val input = EditText(this)
        input.hint = "Enter Transaction ID"
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
            addView(input)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Pay $$amount")
            .setMessage("Pay via Wallet or InstaPay and enter the transaction ID.")
            .setView(layout)
            .setPositiveButton("Pay") { _, _ ->
                val transId = input.text.toString()
                lifecycleScope.launch {
                    try {
                        val res = HoustdRepository.payForStudentBooking(bookingId, "wallet", transId)
                        res.onSuccess {
                            Toast.makeText(this@TransactionHistoryActivity, "Payment Successful!", Toast.LENGTH_SHORT).show()
                            loadTransactions()
                        }.onFailure {
                            Toast.makeText(this@TransactionHistoryActivity, it.message ?: "Payment Failed", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@TransactionHistoryActivity, "Crash: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRateDialog(unitId: Int) {
        val ratingBar = android.widget.RatingBar(this, null, android.R.attr.ratingBarStyleIndicator).apply {
            numStars = 5
            stepSize = 1.0f
            rating = 5.0f
            setIsIndicator(false)
        }
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = android.view.Gravity.CENTER
        }
        ratingBar.layoutParams = layoutParams

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
            gravity = android.view.Gravity.CENTER
            addView(ratingBar)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Rate Unit")
            .setView(layout)
            .setPositiveButton("Submit") { _, _ ->
                val rating = ratingBar.rating.toInt()
                if (rating !in 1..5) {
                    Toast.makeText(this, "Enter a valid rating (1-5)", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    try {
                        val res = HoustdRepository.rateStudentUnit(unitId, rating)
                        res.onSuccess {
                            Toast.makeText(this@TransactionHistoryActivity, "Rated successfully!", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(this@TransactionHistoryActivity, it.message ?: "Failed to rate", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@TransactionHistoryActivity, "Crash: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

package com.houstd.app.ui.auth

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.util.PrefsManager
import kotlinx.coroutines.launch
import com.houstd.app.databinding.ActivityOtpBinding
import com.houstd.app.data.model.UserRole
import com.houstd.app.ui.admin.AdminDashboardActivity
import com.houstd.app.ui.owner.OwnerHomeActivity
import com.houstd.app.ui.student.StudentHomeActivity

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private var countDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val email = intent.getStringExtra("EMAIL") ?: ""
        val role  = intent.getStringExtra("ROLE")  ?: UserRole.STUDENT.name
        binding.tvSubtitle.text = "Enter the 6 digit code that we just sent to\n$email"

        binding.btnBack.setOnClickListener { finish() }
        setupOtpAutoAdvance()
        startTimer()

        binding.btnSubmitOtp.setOnClickListener {
            val otp = listOf(binding.otp1, binding.otp2, binding.otp3, binding.otp4, binding.otp5, binding.otp6)
                .joinToString("") { it.text.toString().trim() }
            if (otp.length != 6) {
                Toast.makeText(this, "Enter the 6-digit code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.btnSubmitOtp.isEnabled = false
            lifecycleScope.launch {
                val result = HoustdRepository.verifyOtp(this@OtpActivity, email, otp)
                binding.btnSubmitOtp.isEnabled = true
                val user = result.getOrElse { err ->
                    Toast.makeText(this@OtpActivity, err.message ?: "Verification failed", Toast.LENGTH_LONG).show()
                    return@launch
                }
                if (user.status.equals("pending", ignoreCase = true)) {
                    Toast.makeText(
                        this@OtpActivity,
                        "Your account is waiting for admin approval.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                val dest = when (user.role) {
                    "admin" -> AdminDashboardActivity::class.java
                    "owner" -> OwnerHomeActivity::class.java
                    else -> PreferencesFormActivity::class.java
                }
                startActivity(Intent(this@OtpActivity, dest).apply {
                    putExtra("USER_NAME", PrefsManager.getUserName(this@OtpActivity))
                    putExtra("USER_EMAIL", PrefsManager.getUserEmail(this@OtpActivity))
                    putExtra("USER_ROLE", PrefsManager.getUserRole(this@OtpActivity))
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
        }

        binding.tvResend.setOnClickListener { startTimer() }
    }

    private fun setupOtpAutoAdvance() {
        val boxes = listOf(binding.otp1, binding.otp2, binding.otp3,
                           binding.otp4, binding.otp5, binding.otp6)
        boxes.forEachIndexed { index, editText ->
            editText.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1 && index < boxes.size - 1) {
                        boxes[index + 1].requestFocus()
                    }
                }
            })
        }
    }

    private fun startTimer() {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secs = millisUntilFinished / 1000
                binding.tvTimer.text = String.format("00:%02d", secs)
            }
            override fun onFinish() { binding.tvTimer.text = "00:00" }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}

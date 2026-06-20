package com.houstd.app.ui.common

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.databinding.ActivitySuccessPremiumBinding

class SuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySuccessPremiumBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySuccessPremiumBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val title = intent.getStringExtra("TITLE") ?: "Action Successful!"
        val message = intent.getStringExtra("MESSAGE") ?: "Your request has been processed successfully."
        val btnText = intent.getStringExtra("BTN_TEXT") ?: "Back to Dashboard"

        binding.tvSuccessTitle.text = title
        binding.tvSuccessMessage.text = message
        binding.btnDone.text = btnText

        // Animate checkmark
        binding.ivCheck.scaleX = 0f
        binding.ivCheck.scaleY = 0f
        binding.ivCheck.animate().scaleX(1.2f).scaleY(1.2f).setDuration(400).withEndAction {
            binding.ivCheck.animate().scaleX(1f).scaleY(1f).setDuration(200).start()
        }.start()

        binding.btnDone.setOnClickListener {
            finish()
        }
    }
}

package com.houstd.app.ui.common

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.databinding.ActivityChangePasswordBinding

class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChangePasswordBinding
    private var show1 = false; private var show2 = false; private var show3 = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChangePasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.ibToggle1.setOnClickListener { show1 = !show1; toggleVis(binding.etCurrentPassword, show1, binding.ibToggle1) }
        binding.ibToggle2.setOnClickListener { show2 = !show2; toggleVis(binding.etNewPassword,     show2, binding.ibToggle2) }
        binding.ibToggle3.setOnClickListener { show3 = !show3; toggleVis(binding.etConfirmPassword,  show3, binding.ibToggle3) }

        // BUG FIX: was just calling finish() with no validation
        binding.btnUpdatePassword.setOnClickListener {
            val current = binding.etCurrentPassword.text.toString()
            val newPass  = binding.etNewPassword.text.toString()
            val confirm  = binding.etConfirmPassword.text.toString()

            if (current.isEmpty()) { binding.etCurrentPassword.error = "Required"; return@setOnClickListener }
            if (newPass.length < 6) { binding.etNewPassword.error = "Min 6 characters"; return@setOnClickListener }
            if (newPass != confirm) { binding.etConfirmPassword.error = "Passwords don't match"; return@setOnClickListener }

            startActivity(Intent(this, SuccessActivity::class.java).apply {
                putExtra("TITLE_PLAIN",    "Password Changed ")
                putExtra("TITLE_BOLD",     "successfully!")
                putExtra("BTN_PRIMARY",    "Back")
                putExtra("SHOW_SECONDARY", false)
            })
            finish()
        }
    }

    private fun toggleVis(et: android.widget.EditText, show: Boolean, btn: android.widget.ImageButton) {
        et.inputType = if (show) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                       else      InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        btn.setImageResource(if (show) R.drawable.ic_eye_on else R.drawable.ic_eye_off)
        et.setSelection(et.text.length)
    }
}

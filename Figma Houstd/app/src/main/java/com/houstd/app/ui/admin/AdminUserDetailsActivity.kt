package com.houstd.app.ui.admin

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R
import com.houstd.app.databinding.ActivityAdminUserDetailsBinding
import com.houstd.app.ui.common.loadNetworkImage

class AdminUserDetailsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminUserDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminUserDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        val name = intent.getStringExtra("USER_NAME") ?: "Unknown"
        val email = intent.getStringExtra("USER_EMAIL") ?: "No Email"
        val phone = intent.getStringExtra("USER_PHONE") ?: "No Phone"
        val role = intent.getStringExtra("USER_ROLE") ?: "Student"
        val status = intent.getStringExtra("USER_STATUS")
        val photoUrl = intent.getStringExtra("USER_PHOTO")
        val signatureUrl = intent.getStringExtra("USER_SIGNATURE")
        val idFrontUrl = intent.getStringExtra("USER_ID_FRONT")
        val idBackUrl = intent.getStringExtra("USER_ID_BACK")

        binding.tvUserName.text = name
        binding.tvUserEmail.text = email
        binding.tvUserPhone.text = phone
        binding.tvUserRole.text = role
        
        binding.tvUserStatus.text = status?.replaceFirstChar { it.uppercase() } ?: "Active"
        if (status.equals("blocked", ignoreCase = true)) {
            binding.tvUserStatus.setTextColor(getColor(R.color.white))
            binding.tvUserStatus.setBackgroundResource(R.drawable.bg_chip_error)
        } else {
            binding.tvUserStatus.setTextColor(getColor(R.color.primary_green))
            binding.tvUserStatus.setBackgroundResource(R.drawable.bg_chip_unselected)
        }

        binding.ivUserPhoto.loadNetworkImage(photoUrl, R.drawable.placeholder_avatar)
        
        if (signatureUrl != null) {
            binding.ivSignature.loadNetworkImage(signatureUrl)
        } else {
            binding.ivSignature.visibility = View.GONE
        }

        if (idFrontUrl != null) {
            binding.ivIdFront.loadNetworkImage(idFrontUrl)
        } else {
            binding.ivIdFront.visibility = View.GONE
        }

        if (idBackUrl != null) {
            binding.ivIdBack.loadNetworkImage(idBackUrl)
        } else {
            binding.ivIdBack.visibility = View.GONE
        }
    }
}

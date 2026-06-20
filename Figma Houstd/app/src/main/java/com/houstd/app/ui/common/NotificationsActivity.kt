package com.houstd.app.ui.common

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.lifecycle.lifecycleScope
import com.houstd.app.databinding.ActivityNotificationsBinding
import com.houstd.app.ui.adapter.NotificationAdapter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch

class NotificationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        loadNotifications()

        binding.tvMarkAllRead.setOnClickListener {
            lifecycleScope.launch {
                com.houstd.app.data.repository.HoustdRepository.markAllNotificationsRead()
                loadNotifications()
            }
        }
    }

    private fun loadNotifications() {
        lifecycleScope.launch {
            val res = com.houstd.app.data.repository.HoustdRepository.loadNotifications()
            res.onSuccess { notifications ->
                val mapped = notifications.map { dto ->
                    var dataStr: String? = null
                    if (dto.data is String) dataStr = dto.data
                    else if (dto.data != null) {
                        try { dataStr = com.google.gson.Gson().toJson(dto.data) } catch(e: Exception){}
                    }
                    com.houstd.app.data.model.Notification(
                        id = dto.id.toString(),
                        title = dto.title ?: "Notification",
                        message = dto.message ?: "",
                        time = dto.createdAt ?: "",
                        isRead = dto.isRead ?: false,
                        type = dto.type,
                        data = dataStr
                    )
                }
                val adapter = com.houstd.app.ui.adapter.NotificationAdapter(mapped.toMutableList()) { notif ->
                    if (!notif.isRead) {
                        lifecycleScope.launch {
                            val markRes = com.houstd.app.data.repository.HoustdRepository.markNotificationRead(notif.id.toInt())
                            if (markRes.isSuccess) {
                                loadNotifications() // Reload to reflect changes
                            }
                        }
                    }

                    if (notif.type == "booking_status" && notif.data != null) {
                        try {
                            val json = org.json.JSONObject(notif.data)
                            val status = json.optString("status", "")
                            if (status == "APPROVED") {
                                val ownerId = json.optInt("owner_id", -1)
                                if (ownerId > 0) {
                                    lifecycleScope.launch {
                                        val chatRes = com.houstd.app.data.repository.HoustdRepository.startDirectChat(ownerId)
                                        chatRes.onSuccess { threadId ->
                                            val intent = android.content.Intent(this@NotificationsActivity, com.houstd.app.ui.chat.ChatHostActivity::class.java).apply {
                                                putExtra("CHAT_MODE", "direct")
                                                putExtra("THREAD_ID", threadId)
                                                putExtra("PEER_ID", ownerId)
                                                putExtra("CHAT_TITLE", "Property Owner")
                                                putExtra("CHAT_SUBTITLE", "Online")
                                            }
                                            startActivity(intent)
                                        }.onFailure {
                                            android.widget.Toast.makeText(this@NotificationsActivity, "Could not open chat: ${it.message}", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("NotifError", "Error parsing notification data", e)
                        }
                    }
                }
                binding.rvNotifications.layoutManager = LinearLayoutManager(this@NotificationsActivity)
                binding.rvNotifications.adapter = adapter
            }.onFailure { err ->
                android.widget.Toast.makeText(this@NotificationsActivity, "Failed: ${err.message}", android.widget.Toast.LENGTH_LONG).show()
                android.util.Log.e("NotifError", "Error", err)
            }
        }
    }
}

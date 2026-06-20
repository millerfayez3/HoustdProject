package com.houstd.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.houstd.app.R
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.util.PrefsManager

class NotificationWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!PrefsManager.isLoggedIn(context) || PrefsManager.getAuthToken(context).isNullOrBlank()) {
            return Result.success()
        }

        return try {
            // 1. Chat notifications
            val chatRes = HoustdRepository.getUnreadCount()
            chatRes.onSuccess { count ->
                val lastCount = PrefsManager.getLastUnreadChatCount(context)
                if (count > lastCount) {
                    val diff = count - lastCount
                    val msg = if (diff == 1) "You have a new unread message!" else "You have $diff new unread messages!"
                    showNotification("New Messages", msg)
                }
                PrefsManager.setLastUnreadChatCount(context, count)
            }

            // 2. Database notifications
            val notifRes = HoustdRepository.loadNotifications()
            notifRes.onSuccess { list ->
                val lastNotifiedId = PrefsManager.getLastNotifiedId(context)
                if (list.isNotEmpty()) {
                    val maxInList = list.maxOf { it.id }
                    if (lastNotifiedId == 0) {
                        PrefsManager.setLastNotifiedId(context, maxInList)
                    } else {
                        var maxId = lastNotifiedId
                        val newNotifs = list.filter { it.id > lastNotifiedId }.sortedBy { it.id }
                        for (notif in newNotifs) {
                            showNotification(notif.title ?: "Houstd Alert", notif.message ?: "You have a new update.")
                            if (notif.id > maxId) {
                                maxId = notif.id
                            }
                        }
                        if (maxId > lastNotifiedId) {
                            PrefsManager.setLastNotifiedId(context, maxId)
                        }
                    }
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "houstd_chat_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Chat Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new chat messages and updates"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val role = PrefsManager.getUserRole(context)
        val targetActivity = when (role.trim().lowercase()) {
            "owner" -> com.houstd.app.ui.owner.OwnerHomeActivity::class.java
            "admin" -> com.houstd.app.ui.admin.AdminDashboardActivity::class.java
            else -> com.houstd.app.ui.student.StudentHomeActivity::class.java
        }

        val intent = Intent(context, targetActivity).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, System.currentTimeMillis().toInt(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}

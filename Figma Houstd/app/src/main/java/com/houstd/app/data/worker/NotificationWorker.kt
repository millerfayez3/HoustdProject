package com.houstd.app.data.worker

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
import com.houstd.app.ui.auth.SplashActivity
import com.houstd.app.util.PrefsManager

class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        if (!PrefsManager.isLoggedIn(context)) return Result.success()

        val res = HoustdRepository.loadNotifications()
        if (res.isSuccess) {
            val notifications = res.getOrNull() ?: return Result.success()
            val unread = notifications.filter { it.isRead == false }
            
            val lastNotifiedId = PrefsManager.getLastNotifiedId(context)
            val newUnread = unread.filter { (it.id ?: 0) > lastNotifiedId }
            
            if (newUnread.isNotEmpty()) {
                val maxId = newUnread.maxOf { it.id ?: 0 }
                PrefsManager.setLastNotifiedId(context, maxId)
                
                // Show notification for the latest one
                val latest = newUnread.first()
                showNotification(latest.title ?: "New Notification", latest.message ?: "")
            }
        }

        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "houstd_notifications"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Houstd Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for payments and bookings"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, SplashActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher) // Use default launcher icon as a fallback
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}

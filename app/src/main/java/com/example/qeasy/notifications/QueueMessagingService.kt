package com.example.qeasy.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.qeasy.R
import android.util.Log
import com.example.qeasy.auth.data.AuthApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QueueMessagingService : FirebaseMessagingService() {

    companion object {
        private const val CHANNEL_ID = "qeasy_queue_updates"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        val user = FirebaseAuth.getInstance().currentUser ?: return

        user.getIdToken(false).addOnCompleteListener { task ->
            val idToken = if (task.isSuccessful) task.result?.token else null
            if (idToken.isNullOrBlank()) {
                Log.w("QEasyFCM", "Could not get auth token for FCM refresh")
                return@addOnCompleteListener
            }

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    AuthApi.registerDeviceToken(idToken, token)
                    Log.d("QEasyFCM", "Refreshed device token registered")
                } catch (e: Exception) {
                    Log.e("QEasyFCM", "Refreshed device-token registration failed", e)
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "QEasy Queue Update"

        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Your queue is getting closer."

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this)
            .notify(message.messageId?.hashCode() ?: System.currentTimeMillis().toInt(), notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Queue updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications about your QEasy queue position"
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}

package com.qeasy

import com.google.cloud.firestore.Firestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.MulticastMessage

interface QueueNotificationSender {
    fun sendThreeTurnsRemaining(
        uid: String,
        queueId: String,
        tokenNumber: Long
    ): Boolean
}

class FirebaseQueueNotificationSender(
    private val db: Firestore,
    private val messaging: FirebaseMessaging = FirebaseMessaging.getInstance()
) : QueueNotificationSender {

    override fun sendThreeTurnsRemaining(
        uid: String,
        queueId: String,
        tokenNumber: Long
    ): Boolean {
        val tokenDocuments = db.collection("users")
            .document(uid)
            .collection("deviceTokens")
            .get()
            .get()
            .documents
            .mapNotNull { document ->
                document.getString("token")?.let { document to it }
            }
            .distinctBy { it.second }

        if (tokenDocuments.isEmpty()) {
            println("FCM: No registered device tokens for user $uid")
            return false
        }

        var successCount = 0
        var failureCount = 0

        tokenDocuments.chunked(500).forEach { batch ->
            val message = MulticastMessage.builder()
                .addAllTokens(batch.map { it.second })
                .putData("title", "Your turn is getting closer!")
                .putData(
                    "body",
                    "There are 3 people ahead of you. Please get ready."
                )
                .putData("queueId", queueId)
                .putData("tokenNumber", tokenNumber.toString())
                .build()

            val response = messaging.sendEachForMulticast(message)

            successCount += response.successCount
            failureCount += response.failureCount

            response.responses.forEachIndexed { index, sendResponse ->
                if (!sendResponse.isSuccessful) {
                    val exception = sendResponse.exception

                    println(
                        "FCM failed for token: ${exception?.messagingErrorCode}"
                    )

                    if (
                        exception?.messagingErrorCode ==
                        MessagingErrorCode.UNREGISTERED
                    ) {
                        try {
                            batch[index].first.reference.delete().get()
                            println("FCM: Removed expired device token")
                        } catch (e: Exception) {
                            println("FCM: Could not remove expired token: ${e.message}")
                        }
                    }
                }
            }
        }

        println(
            "FCM notification result: $successCount successful, " +
                "$failureCount failed"
        )

        return successCount > 0
    }
}

package com.qeasy

import com.google.cloud.firestore.Firestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.MulticastMessage

interface QueueNotificationSender {
    fun sendThreeTurnsRemaining(uid: String, queueId: String, tokenNumber: Long)
}

class FirebaseQueueNotificationSender(
    private val db: Firestore,
    private val messaging: FirebaseMessaging = FirebaseMessaging.getInstance()
) : QueueNotificationSender {

    override fun sendThreeTurnsRemaining(
        uid: String,
        queueId: String,
        tokenNumber: Long
    ) {
        val tokens = db.collection("users")
            .document(uid)
            .collection("deviceTokens")
            .get()
            .get()
            .documents
            .mapNotNull { it.getString("token") }
            .distinct()

        if (tokens.isEmpty()) return

        val message = MulticastMessage.builder()
            .addAllTokens(tokens)
            .putData("title", "Your turn is getting closer!")
            .putData(
                "body",
                "There are 3 people ahead of you. Please get ready."
            )
            .putData("queueId", queueId)
            .putData("tokenNumber", tokenNumber.toString())
            .build()

        messaging.sendEachForMulticast(message)
    }
}

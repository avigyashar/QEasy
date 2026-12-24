package com.qeasy

import com.google.cloud.firestore.Firestore
import java.security.MessageDigest

interface DeviceTokenRepository {
    fun save(uid: String, token: String)
}

class FirestoreDeviceTokenRepository(
    private val db: Firestore
) : DeviceTokenRepository {

    override fun save(uid: String, token: String) {
        val tokenId = MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        db.collection("users")
            .document(uid)
            .collection("deviceTokens")
            .document(tokenId)
            .set(
                mapOf(
                    "token" to token,
                    "updatedAt" to System.currentTimeMillis(),
                    "platform" to "android"
                )
            )
            .get()
    }
}

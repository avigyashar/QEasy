package com.qeasy

import com.google.cloud.firestore.Firestore
import java.util.concurrent.ExecutionException

interface UserRepository {
    fun findOrCreate(uid: String, mobile: String): User
}

// Users live in the Firestore collection "users". The document id is the Firebase user id.
class FirestoreUserRepository(private val db: Firestore) : UserRepository {
    private val users = db.collection("users")

    override fun findOrCreate(uid: String, mobile: String): User {
        val ref = users.document(uid)
        try {
            // create() fails if the document exists, so two logins cannot make two users.
            ref.create(
                mapOf(
                    "mobile" to mobile,
                    "role" to "customer",
                    "priorityStatus" to "none",
                    "createdAt" to System.currentTimeMillis(),
                )
            ).get()
        } catch (e: ExecutionException) {
            // Already registered from an earlier login: that is fine. A real problem shows up below.
        }
        val snap = ref.get().get()
        check(snap.exists()) { "User was not saved" }
        return User(
            userId = snap.id,
            name = snap.getString("name"),
            mobile = snap.getString("mobile") ?: mobile,
            role = snap.getString("role") ?: "customer",
            priorityStatus = snap.getString("priorityStatus") ?: "none",
        )
    }
}

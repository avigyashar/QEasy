package com.example.qeasy.auth

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Reads users/{uid}. Only the role is needed by this feature (to show the staff walk-in screen). */
interface ProfileRepository {
    suspend fun loadRole(uid: String): UserRole
}

class FirestoreProfileRepository(private val db: FirebaseFirestore) : ProfileRepository {
    override suspend fun loadRole(uid: String): UserRole {
        val snapshot = db.collection("users").document(uid).get().await()
        return UserRole.fromValue(snapshot.getString("role"))
    }
}

package com.example.qeasy.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : AuthRepository {

    override val currentUid: String? get() = auth.currentUser?.uid

    override fun observeUid(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signUp(name: String, email: String, password: String): String {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: error("Firebase returned no user after sign-up")

        val profile = mapOf(
            "name" to name,
            "email" to (user.email ?: email),
            "role" to UserRole.CUSTOMER.value,
        )
        try {
            db.collection(USERS).document(user.uid).set(profile).await()
        } catch (e: Exception) {
            // Roll back so the account and the profile never get out of sync.
            withContext(NonCancellable) {
                try {
                    user.delete().await()
                } catch (deleteFailure: Exception) {
                    auth.signOut()
                }
            }
            throw e
        }
        return user.uid
    }

    override fun signOut() = auth.signOut()

    private companion object {
        const val USERS = "users"
    }
}

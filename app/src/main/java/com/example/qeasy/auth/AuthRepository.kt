package com.example.qeasy.auth

import kotlinx.coroutines.flow.Flow

/** Everything the UI needs from Firebase Authentication. Keeps Firebase types out of the screens. */
interface AuthRepository {
    /** The signed-in user's uid right now, or null. Firebase restores a previous session on its own. */
    val currentUid: String?

    /** Emits the uid whenever someone signs in or out (null = signed out). */
    fun observeUid(): Flow<String?>

    /**
     * Creates the Firebase Auth user, then saves users/{uid} = {name, email, role: "customer"}.
     * If saving the profile fails the new auth user is deleted again, so the person can retry
     * with the same email. Returns the new uid. Throws a Firebase exception on failure;
     * use [AuthErrorMapper] to turn it into a message.
     */
    suspend fun signUp(name: String, email: String, password: String): String

    fun signOut()
}

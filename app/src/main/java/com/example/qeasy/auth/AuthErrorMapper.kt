package com.example.qeasy.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

enum class FormField { NAME, EMAIL, PASSWORD }

/** A message safe to show to the user, optionally tied to one form field. */
data class AuthFailure(val message: String, val field: FormField? = null)

/** Turns Firebase exceptions into plain-language messages. */
object AuthErrorMapper {
    fun map(e: Throwable): AuthFailure = when (e) {
        // WeakPassword is a subclass of InvalidCredentials, so it must be checked first.
        is FirebaseAuthWeakPasswordException -> AuthFailure(
            "That password is too weak. Use at least 8 characters with letters and numbers.",
            FormField.PASSWORD,
        )
        is FirebaseAuthUserCollisionException -> AuthFailure(
            "An account with this email already exists. Try logging in instead.",
            FormField.EMAIL,
        )
        is FirebaseAuthInvalidCredentialsException -> AuthFailure(
            "That email address doesn't look right.",
            FormField.EMAIL,
        )
        is FirebaseNetworkException -> AuthFailure(NO_CONNECTION)
        is FirebaseTooManyRequestsException -> AuthFailure("Too many attempts. Wait a few minutes and try again.")
        is FirebaseAuthException -> if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") {
            AuthFailure("Email sign-up is turned off for this Firebase project. Ask the project owner to enable it.")
        } else {
            AuthFailure("We couldn't create your account (${e.errorCode}). Please try again.")
        }
        is FirebaseFirestoreException -> when (e.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthFailure(
                "Your account was not created because the profile couldn't be saved (permission denied). " +
                    "Ask the project owner to publish firestore.rules.",
            )
            FirebaseFirestoreException.Code.UNAVAILABLE -> AuthFailure(NO_CONNECTION)
            else -> AuthFailure("We couldn't save your profile, so your account was not created. Please try again.")
        }
        else -> AuthFailure("Something went wrong while creating your account. Please try again.")
    }

    private const val NO_CONNECTION = "No internet connection. Check your network and try again."
}

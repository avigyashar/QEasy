package com.example.qeasy.queue.data

import com.example.qeasy.queue.domain.QueueException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Plain-language messages for anything that can go wrong while reading or writing queues. */
object FirestoreErrors {
    private const val GENERIC = "Something went wrong. Please try again."

    fun userMessage(e: Throwable): String = when (e) {
        is QueueException -> e.message ?: GENERIC
        is FirebaseFirestoreException -> when (e.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "You don't have permission to do that. If this is unexpected, ask the project owner to publish firestore.rules."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "No connection. Check your internet and try again."
            FirebaseFirestoreException.Code.ABORTED ->
                "The queue is very busy right now. Please try again."
            else -> GENERIC
        }
        else -> GENERIC
    }
}

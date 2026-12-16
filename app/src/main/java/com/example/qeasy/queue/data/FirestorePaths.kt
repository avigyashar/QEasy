package com.example.qeasy.queue.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore

/** The Firestore layout agreed with the team (see HOW_IT_WORKS.md). Change names here only. */
internal class FirestorePaths(private val db: FirebaseFirestore) {
    fun services(): CollectionReference = db.collection("services")
    fun service(serviceId: String): DocumentReference = services().document(serviceId)
    fun day(serviceId: String, date: String): DocumentReference =
        service(serviceId).collection("days").document(date)
    fun tokens(serviceId: String, date: String): CollectionReference = day(serviceId, date).collection("tokens")
    fun token(serviceId: String, date: String, tokenId: String): DocumentReference =
        tokens(serviceId, date).document(tokenId)
}

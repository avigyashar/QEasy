
package com.example.qeasy

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ReportRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun submitReport(
        serviceName: String,
        title: String,
        description: String
    ) {
        val user = auth.currentUser
            ?: throw IllegalStateException(
                "Please log in before submitting a report."
            )

        val report = hashMapOf(
            "userId" to user.uid,
            "serviceName" to serviceName,
            "title" to title,
            "description" to description,
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("reports")
            .add(report)
            .await()
    }
}

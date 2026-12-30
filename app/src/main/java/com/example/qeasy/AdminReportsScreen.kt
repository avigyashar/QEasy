
package com.example.qeasy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

data class AdminReport(
    val id: String,
    val userId: String,
    val serviceName: String,
    val title: String,
    val description: String,
    val status: String,
    val createdAt: Timestamp?
)

@Composable
fun AdminReportsScreen(
    onBack: () -> Unit = {}
) {
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    val db = remember { FirebaseFirestore.getInstance() }

    DisposableEffect(Unit) {
        val listener: ListenerRegistration =
            db.collection("reports")
                .addSnapshotListener { snapshot, error ->

                    if (error != null) {
                        errorMessage = error.message
                            ?: "Unable to load reports."
                        isLoading = false
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        reports = snapshot.documents.map { document ->
                            AdminReport(
                                id = document.id,
                                userId = document.getString("userId") ?: "",
                                serviceName = document.getString("serviceName") ?: "",
                                title = document.getString("title") ?: "",
                                description = document.getString("description") ?: "",
                                status = document.getString("status") ?: "PENDING",
                                createdAt = document.getTimestamp("createdAt")
                            )
                        }
                    }

                    isLoading = false
                    errorMessage = ""
                }

        onDispose {
            listener.remove()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Submitted Reports",
                style = MaterialTheme.typography.headlineSmall
            )

            TextButton(onClick = onBack) {
                Text("Back")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Total Reports: ${reports.size}",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Pending Reports: ${reports.count { it.status == "PENDING" }}",
            color = MaterialTheme.colorScheme.error
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        } else if (reports.isEmpty()) {
            Text("No reports submitted yet.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reports, key = { it.id }) { report ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = report.title,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Service: ${report.serviceName}")
                            Text("Description: ${report.description}")

                            Text(
                                text = "Status: ${report.status}",
                                color = if (report.status == "PENDING")
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.primary
                            )

                            Text(
                                text = "Submitted: ${
                                    report.createdAt?.toDate()?.let {
                                        SimpleDateFormat(
                                            "dd MMM yyyy, hh:mm a",
                                            Locale.getDefault()
                                        ).format(it)
                                    } ?: "Date unavailable"
                                }",
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (report.status == "PENDING") {
                                Button(
                                    onClick = {
                                        db.collection("reports")
                                            .document(report.id)
                                            .update("status", "RESOLVED")
                                            .addOnFailureListener { exception ->
                                                errorMessage =
                                                    exception.message
                                                        ?: "Unable to update report."
                                            }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Mark as Resolved")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



package com.example.qeasy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun ReportScreen(
    onSubmit: (String, String, String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit = {}
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var serviceName by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val repository = remember { ReportRepository() }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Report an Issue",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Tell us about the problem you experienced.")

        OutlinedTextField(
            value = serviceName,
            onValueChange = {
                serviceName = it
                errorMessage = ""
            },
            label = { Text("Organisation / Service Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isSubmitting
        )

        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                errorMessage = ""
            },
            label = { Text("Report Title") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isSubmitting
        )

        OutlinedTextField(
            value = description,
            onValueChange = {
                description = it
                errorMessage = ""
            },
            label = { Text("Describe the Issue") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            enabled = !isSubmitting
        )

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (successMessage.isNotEmpty()) {
            Text(
                text = successMessage,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Button(
            onClick = {
                if (
                    serviceName.isBlank() ||
                    title.isBlank() ||
                    description.isBlank()
                ) {
                    errorMessage = "Please fill in all fields."
                    successMessage = ""
                } else {
                    errorMessage = ""
                    successMessage = ""

                    coroutineScope.launch {
                        isSubmitting = true

                        try {
                            repository.submitReport(
                                serviceName.trim(),
                                title.trim(),
                                description.trim()
                            )

                            successMessage = "Report submitted successfully!"

                            onSubmit(
                                serviceName.trim(),
                                title.trim(),
                                description.trim()
                            )

                            serviceName = ""
                            title = ""
                            description = ""

                        } catch (e: Exception) {
                            errorMessage = e.message
                                ?: "Unable to submit report. Please try again."
                        } finally {
                            isSubmitting = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSubmitting
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Submitting...")
            } else {
                Text("Submit Report")
            }
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSubmitting
        ) {
            Text("Go Back")
        }
    }
}

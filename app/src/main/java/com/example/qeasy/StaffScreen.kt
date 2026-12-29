package com.example.qeasy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview

private const val DEMO_PIN = "1234" // demo only, not real security

@Composable
fun ProfileScreen() {
    var loggedIn by rememberSaveable { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    if (loggedIn) {
        BackHandler { loggedIn = false }
        StaffDashboard(onLogout = { loggedIn = false; pin = "" })
    } else ListPage("Staff login") {
        item {
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it; error = false },
                label = { Text("Staff PIN") },
                isError = error,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )
        }
        if (error) item { Text("Wrong PIN", color = MaterialTheme.colorScheme.error) }
        item { Button(onClick = { loggedIn = pin == DEMO_PIN; error = !loggedIn }) { Text("Log in") } }
    }
}

@Composable
private fun StaffDashboard(onLogout: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(QueueStore.queues.first().name) }
    val q = QueueStore.queues.firstOrNull { it.name == selected } ?: QueueStore.queues.first()
    fun act(change: (ServiceQueue) -> ServiceQueue) = QueueStore.update(q.name, change)

    ListPage("Staff dashboard") {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                QueueStore.queues.forEach {
                    FilterChip(it.name == q.name, { selected = it.name }, { Text(it.name) })
                }
            }
        }
        item {
            Text("Now serving", fontSize = 13.sp)
            Text(q.serving?.let { q.label(it.number) } ?: "—", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            Text("${q.waiting.size} waiting • " + if (q.open) "Open" else "Paused")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { act { it.serveNext() } },
                    enabled = q.serving != null || q.waiting.isNotEmpty()
                ) { Text(if (q.waiting.isEmpty()) "Finish" else "Serve next") }
                OutlinedButton(onClick = { act { it.skip() } }, enabled = q.serving != null) { Text("Skip") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { act { it.join(mine = false) } }, enabled = q.open) { Text("Add walk-in") }
                OutlinedButton(onClick = { act { it.copy(open = !it.open) } }) {
                    Text(if (q.open) "Pause joining" else "Reopen")
                }
            }
        }
        item { Text("Waiting: " + q.waiting.joinToString { q.label(it.number) }.ifEmpty { "none" }) }
        q.skipped.forEach { t ->
            item {
                TextButton(onClick = { act { it.recall(t.number) } }) { Text("Recall ${q.label(t.number)}") }
            }
        }
        item { TextButton(onClick = onLogout) { Text("Log out") } }
    }
}
@Preview(showBackground = true)
@Composable
fun StaffLoginPreview() {
    MaterialTheme { ProfileScreen() }
}
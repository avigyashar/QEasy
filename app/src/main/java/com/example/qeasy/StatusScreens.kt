package com.example.qeasy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ListPage(title: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(title, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold) }
        content()
    }
}

@Composable
fun NotificationsScreen() {
    // Mark as read when the user leaves, so new ones stay highlighted while viewing
    DisposableEffect(Unit) { onDispose { QueueStore.markAllRead() } }
    ListPage("Notifications") {
        if (QueueStore.notifications.isEmpty()) item { Text("No notifications yet") }
        items(QueueStore.notifications) { n ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (n.read) n.queueName else "● ${n.queueName}", fontWeight = FontWeight.Bold)
                    Text(n.message, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun MyQueuesScreen(onOpen: (String) -> Unit) {
    val mine = QueueStore.queues.filter { it.myToken != null }
    ListPage("My queues") {
        if (mine.isEmpty()) item { Text("You haven't joined a queue yet") }
        items(mine, key = { it.name }) { q ->
            val t = q.myToken!!
            Card(onClick = { onOpen(q.name) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(q.name, fontWeight = FontWeight.Bold)
                    Text("Token ${q.label(t.number)} • ${t.status.name.lowercase()}")
                    if (t.status == TokenStatus.WAITING) Text("${q.peopleAhead(t)} ahead")
                }
            }
        }
    }
}
@Preview(showBackground = true)
@Composable
fun NotificationsPreview() {
    MaterialTheme { NotificationsScreen() }
}

@Preview(showBackground = true)
@Composable
fun MyQueuesPreview() {
    MaterialTheme { MyQueuesScreen(onOpen = {}) }
}


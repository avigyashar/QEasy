package com.example.qeasy.queue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qeasy.designsystem.MessageCard
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.ScreenTopBar
import com.example.qeasy.queue.domain.JoinResult

/**
 * Service details. The proposal only has a low-fi version of this screen, so it follows that
 * layout (info rows + "Join queue remotely") using the hi-fi colours. Confirm with the team.
 */
@Composable
fun ServiceDetailsScreen(
    onBack: () -> Unit,
    onJoined: (JoinResult) -> Unit,
    onNeedLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServiceDetailsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirming by remember { mutableStateOf(false) }

    LaunchedEffect(state.join) {
        val join = state.join
        if (join is JoinState.Joined) {
            onJoined(join.result)
            viewModel.resetJoin()
        }
    }

    val service = state.service

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        ScreenTopBar(title = service?.name?.ifBlank { null } ?: "Service details", onBack = onBack)

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.notFound -> Column(Modifier.padding(20.dp)) { MessageCard("We couldn't find this service. It may have been removed.") }
            state.loadError != null -> Column(Modifier.padding(20.dp)) { MessageCard(state.loadError.orEmpty()) }
            service != null -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                if (service.address.isNotBlank()) {
                    Text(service.address, color = QColors.Muted, fontSize = 15.sp)
                    Spacer(Modifier.height(16.dp))
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, QColors.Outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        InfoRow("Current waiting", "People in queue", state.activeCount?.toString() ?: "-")
                        HorizontalDivider(color = QColors.Outline)
                        InfoRow("Estimated wait", "Live calculation", state.etaMinutes?.let { "$it min" } ?: "-")
                        HorizontalDivider(color = QColors.Outline)
                        InfoRow("Status", "Today", if (service.open) "Open" else "Closed")
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (service.open) {
                    Text("\u2713 Remote joins available", color = QColors.Muted, fontSize = 14.sp)
                    Text("\u2713 QR check-in at location", color = QColors.Muted, fontSize = 14.sp)
                } else {
                    Text("This service is closed, so new tokens can't be issued right now.", color = QColors.Muted, fontSize = 14.sp)
                }

                val join = state.join
                if (join is JoinState.Failed) {
                    Spacer(Modifier.height(16.dp))
                    MessageCard(join.message)
                }

                Spacer(Modifier.height(24.dp))
                if (state.signedIn) {
                    PrimaryButton(
                        text = "Join queue remotely",
                        onClick = { confirming = true },
                        enabled = service.open,
                        loading = join is JoinState.Joining,
                    )
                } else {
                    Text("Create an account or log in to join a queue.", color = QColors.Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(text = "Create account to join", onClick = onNeedLogin)
                }
            }
        }
    }

    if (confirming && service != null) {
        val ahead = state.activeCount
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Join this queue?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        append("You'll get the next token for ${service.name.ifBlank { "this service" }}.")
                        if (ahead != null) append(" About $ahead ${if (ahead == 1) "person is" else "people are"} ahead of you.")
                        append(" If you already have a token today, you'll keep it.")
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { confirming = false; viewModel.join() }) {
                    Text("Join queue", color = QColors.Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun InfoRow(title: String, caption: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(title, fontWeight = FontWeight.Bold, color = QColors.Navy, fontSize = 15.sp)
            Text(caption, color = QColors.Muted, fontSize = 13.sp)
        }
        Text(value, fontWeight = FontWeight.Bold, color = QColors.Navy, fontSize = 18.sp)
    }
}

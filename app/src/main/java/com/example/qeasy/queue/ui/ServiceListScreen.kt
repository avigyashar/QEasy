package com.example.qeasy.queue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qeasy.designsystem.MessageCard
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.SecondaryButton
import com.example.qeasy.designsystem.StatusPill
import com.example.qeasy.designsystem.TintButton
import com.example.qeasy.queue.model.Service

/** "Explore queues" (hi-fi): search box and a list of services to join. */
@Composable
fun ServiceListScreen(
    isSignedIn: Boolean,
    canAddWalkIns: Boolean,
    onOpenService: (String) -> Unit,
    onScanQr: () -> Unit,
    onWalkIn: () -> Unit,
    onSignOut: () -> Unit,
    onCreateAccount: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ServicesViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Explore queues", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = QColors.Navy)
            if (isSignedIn) {
                TextButton(onClick = onSignOut) { Text("Sign out", color = QColors.Primary, fontWeight = FontWeight.Bold) }
            } else {
                TextButton(onClick = onCreateAccount) { Text("Sign up", color = QColors.Primary, fontWeight = FontWeight.Bold) }
            }
        }
        Text("Pick a service to join its queue", color = QColors.Muted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search clinic, bank or service", color = QColors.Muted) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = QColors.Primary,
                unfocusedBorderColor = QColors.Outline,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
            ),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TintButton("Scan QR", onClick = onScanQr, modifier = Modifier.weight(1f))
            if (canAddWalkIns) {
                SecondaryButton("Add walk-in", onClick = onWalkIn, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Available remote queues", fontWeight = FontWeight.Bold, color = QColors.Navy, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))

        when {
            state.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null -> Column {
                MessageCard(state.error.orEmpty())
                TextButton(onClick = viewModel::load) { Text("Try again") }
            }
            state.visible.isEmpty() -> Text(
                if (state.query.isBlank()) "No services yet. An admin needs to add services in Firestore." else "No services match your search.",
                color = QColors.Muted,
                modifier = Modifier.padding(vertical = 24.dp),
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.visible, key = { it.id }) { service ->
                    ServiceCard(service, onClick = { onOpenService(service.id) })
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(service: Service, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, QColors.Outline),
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    service.name.ifBlank { "Unnamed service" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = QColors.Navy,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(if (service.open) "Open" else "Closed", positive = service.open)
            }
            if (service.address.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(service.address, color = QColors.Muted, fontSize = 14.sp)
            }
        }
    }
}

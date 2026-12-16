package com.example.qeasy.queue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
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
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.ScreenTopBar
import com.example.qeasy.queue.model.tokenLabel

/** Staff screen: pick an open service and issue a physical walk-in token from the shared sequence. */
@Composable
fun WalkInScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WalkInViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        ScreenTopBar(title = "Add walk-in token", onBack = onBack)

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            !state.allowed -> Column(Modifier.padding(20.dp)) { MessageCard("Only staff can add walk-in tokens.") }
            else -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Text("Choose the service the visitor is waiting for.", color = QColors.Muted, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))

                if (state.openServices.isEmpty()) {
                    Text("No services are open right now.", color = QColors.Muted)
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.openServices, key = { it.id }) { service ->
                        val selected = service.id == state.selectedId
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (selected) QColors.Tint else Color.White),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) QColors.Primary else QColors.Outline),
                        ) {
                            Column(Modifier.clickable { viewModel.select(service.id) }.padding(16.dp)) {
                                Text(service.name.ifBlank { "Unnamed service" }, fontWeight = FontWeight.Bold, color = QColors.Navy)
                                if (service.address.isNotBlank()) Text(service.address, color = QColors.Muted, fontSize = 13.sp)
                            }
                        }
                    }
                }

                state.error?.let {
                    MessageCard(it)
                    Spacer(Modifier.height(12.dp))
                }
                state.result?.let { r ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(QColors.SuccessTint, RoundedCornerShape(14.dp))
                            .padding(16.dp),
                    ) {
                        Text("Walk-in token created for ${r.serviceName}", color = QColors.Success, fontSize = 14.sp)
                        Text(tokenLabel(r.token.number), color = QColors.Success, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        Text("Give this number to the visitor.", color = QColors.Success, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                PrimaryButton(
                    text = if (state.result == null) "Create walk-in token" else "Add another walk-in",
                    onClick = viewModel::create,
                    enabled = state.selectedId != null,
                    loading = state.creating,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

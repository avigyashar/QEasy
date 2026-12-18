package com.example.qeasy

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Color definitions used in Live Queue layout
private val QEasyBlue = Color(0xFF3D85F1)
private val QEasyInk = Color(0xFF172B43)
private val QEasyMuted = Color(0xFF607289)
private val QEasyBorder = Color(0xFFE2E9F1)
private val QEasyBackground = Color(0xFFF8FAFD)

@Composable
fun LiveQueueScreen(
    locationName: String = "CityCare Clinic",
    serviceName: String = "General OPD",
    ticketNumber: String = "A-048",
    nowServing: String = "A-042",
    waitTimeMinutes: Int = 18,
    positionAhead: Int = 6,
    onBackClick: (() -> Unit)? = null
) {
    Scaffold(
        containerColor = QEasyBackground,
        bottomBar = {
            QEasyBottomNavigation()
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Back Option
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = QEasyInk
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = locationName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = QEasyInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$serviceName • Ticket #$ticketNumber",
                        fontSize = 13.sp,
                        color = QEasyMuted
                    )
                }
            }

            // Queue Ticket Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, QEasyBorder)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "YOUR QUEUE NUMBER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = QEasyMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ticketNumber,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = QEasyBlue
                    )
                    Text(
                        text = "Keep this number handy",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = QEasyMuted
                    )
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color(0xFFE8EEF5))
                    Spacer(Modifier.height(16.dp))
                    Row {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NOW SERVING", fontSize = 11.sp, color = QEasyMuted)
                            Spacer(Modifier.height(8.dp))
                            Text(nowServing, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = QEasyInk)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("YOUR POSITION", fontSize = 11.sp, color = QEasyMuted)
                            Spacer(Modifier.height(8.dp))
                            Text("#$positionAhead", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = QEasyInk)
                        }
                    }
                }
            }

            WaitEstimateCard(waitTimeMinutes = waitTimeMinutes, positionAhead = positionAhead)
            QueueUpdateCard()
        }
    }
}

@Composable
private fun WaitEstimateCard(
    waitTimeMinutes: Int,
    positionAhead: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, QEasyBorder)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("ESTIMATED WAIT", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QEasyMuted)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$waitTimeMinutes min", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, color = QEasyInk)
                Spacer(Modifier.weight(1f))
                Text("$positionAhead people ahead", fontSize = 12.sp, color = QEasyMuted)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { 0.30f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                color = QEasyBlue,
                trackColor = Color(0xFFE9EFF7)
            )
        }
    }
}

@Composable
private fun QueueUpdateCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFEAF2FF), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(Color(0xFFD4E5FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", color = QEasyBlue, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("You're getting closer", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = QEasyInk)
            Spacer(Modifier.height(5.dp))
            Text("We'll notify you when your turn is near.", fontSize = 12.sp, color = QEasyMuted)
            Spacer(Modifier.height(5.dp))
            Text("Queue updates automatically", fontSize = 11.sp, color = QEasyBlue)
        }
    }
}

@Composable
private fun QEasyBottomNavigation() {
    Surface(color = Color.White, shadowElevation = 4.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomNavLabel("Explore")
            BottomNavLabel("My Queues", selected = true)
            BottomNavLabel("Notifications")
            BottomNavLabel("Profile")
        }
    }
}

@Composable
private fun BottomNavLabel(label: String, selected: Boolean = false) {
    Text(
        text = label,
        modifier = Modifier
            .widthIn(min = 70.dp)
            .padding(vertical = 8.dp),
        textAlign = TextAlign.Center,
        fontSize = 10.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = if (selected) QEasyBlue else QEasyMuted
    )
}

@Preview(showBackground = true)
@Composable
fun LiveQueueScreenPreview() {
    MaterialTheme {
        LiveQueueScreen()
    }
}

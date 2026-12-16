package com.example.qeasy.queue.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qeasy.designsystem.MessageCard
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.ScreenTopBar
import com.example.qeasy.designsystem.TintButton
import com.example.qeasy.queue.domain.QrLink

/** "Scan check-in QR" (hi-fi). [onCode] receives a validated service id. */
@Composable
fun QrScanScreen(
    onBack: () -> Unit,
    onCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    var showManual by remember { mutableStateOf(false) }

    fun startScan() {
        error = null
        launchQrScan(context) { outcome ->
            when (outcome) {
                is ScanOutcome.Text -> {
                    val code = QrLink.parseScanned(outcome.raw)
                    if (code == null) error = "That QR code isn't a QEasy queue code. Scan the code shown at reception." else onCode(code)
                }
                ScanOutcome.Cancelled -> Unit
                is ScanOutcome.Failed -> error = outcome.message
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        ScreenTopBar(title = "Scan check-in QR", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text("At the service location", color = QColors.Muted, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(QColors.NavyCard)
                    .clickable { startScan() },
                contentAlignment = Alignment.Center,
            ) {
                ScanFrame(Modifier.size(170.dp))
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(QColors.Tint),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("QR", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = QColors.Muted)
                }
                Text(
                    "Tap to scan",
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                )
            }

            Spacer(Modifier.height(20.dp))
            Text("Scan the QR displayed at reception", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = QColors.Navy)
            Spacer(Modifier.height(4.dp))
            Text(
                "Your token joins the same live queue as remote and staff-created tokens.",
                color = QColors.Muted,
                fontSize = 14.sp,
            )

            if (error != null) {
                Spacer(Modifier.height(16.dp))
                MessageCard(error.orEmpty())
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton("Open scanner", onClick = ::startScan)
            Spacer(Modifier.height(12.dp))
            TintButton("Enter location code instead", onClick = { showManual = true })
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showManual) {
        ManualCodeDialog(
            onDismiss = { showManual = false },
            onCode = { showManual = false; onCode(it) },
        )
    }
}

@Composable
private fun ManualCodeDialog(onDismiss: () -> Unit, onCode: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter location code", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Type the code printed at reception.", color = QColors.Muted, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    singleLine = true,
                    isError = error != null,
                    placeholder = { Text("Location code") },
                    supportingText = error?.let { message -> { Text(message) } },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val code = QrLink.parseManual(text)
                if (code == null) error = "That doesn't look like a valid code." else onCode(code)
            }) { Text("Join queue", color = QColors.Primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The four white corner brackets of the scan frame. */
@Composable
private fun ScanFrame(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 5.dp.toPx()
        val len = 30.dp.toPx()
        val half = stroke / 2
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(Color.White, Offset(x, y), Offset(x + dx * len, y), stroke, StrokeCap.Round)
            drawLine(Color.White, Offset(x, y), Offset(x, y + dy * len), stroke, StrokeCap.Round)
        }
        corner(half, half, 1f, 1f)
        corner(size.width - half, half, -1f, 1f)
        corner(half, size.height - half, 1f, -1f)
        corner(size.width - half, size.height - half, -1f, -1f)
    }
}

package com.example.qeasy.queue.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qeasy.queue.data.TokenStatus

private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Blue = Color(0xFF3B82F6)

// Words for the estimate. "0 minutes" is confusing, so say what it means.
fun waitText(minutes: Int, position: Int?): String = when {
    position == 1 && minutes == 0 -> "You are next"
    minutes <= 0 -> "Any moment now"
    minutes == 1 -> "About 1 minute"
    else -> "About $minutes minutes"
}

@Composable
fun LiveQueueBody(vm: LiveQueueViewModel, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", color = Blue) }
            Spacer(Modifier.weight(1f))
            Text("Live queue", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(64.dp))
        }
        Spacer(Modifier.height(12.dp))

        if (vm.offline) {
            Text(
                "Can't reach the server. Showing the last numbers we had.",
                color = Color(0xFFB45309),
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFEF3C7))
                    .padding(10.dp)
            )
            Spacer(Modifier.height(12.dp))
        }

        val token = vm.token
        if (token == null) {
            JoinView(vm)
        } else {
            TokenView(
                token,
                isCancelling = vm.isCancelling,
                onCancel = vm::cancel,
                onDone = vm::leave
            )
        }

        vm.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Color(0xFFDC2626), fontSize = 13.sp)
        }
    }
}

@Composable
private fun JoinView(vm: LiveQueueViewModel) {
    val s = vm.summary
    Card {
        Text(s?.name ?: "City Clinic", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(16.dp))
        if (s == null) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        } else {
            Stat("People waiting", s.waiting.toString())
            Stat("Estimated wait", if (s.waiting == 0) "No wait" else "${s.estimatedWaitMinutes} min")
            Stat("Now serving", s.nowServing ?: "—")
        }
    }
    Spacer(Modifier.height(20.dp))
    Button(
        onClick = vm::join,
        enabled = !vm.isLoading && s != null,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
    ) { Text(if (vm.isLoading) "Joining…" else "Join queue remotely") }
}

@Composable
private fun TokenView(
    t: TokenStatus,
    isCancelling: Boolean,
    onCancel: () -> Unit,
    onDone: () -> Unit
) {
    Card {
        Text(t.queueName, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(16.dp))
        Text("YOUR TOKEN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Muted)
        Text(t.tokenLabel, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Blue)
        Spacer(Modifier.height(8.dp))
        when (t.status) {
            "waiting" -> {
                val ahead = if (t.peopleAhead == 1) "1 person ahead" else "${t.peopleAhead} people ahead"
                Text(ahead, fontSize = 16.sp, color = Ink)
                Text(
                    "Estimated turn: ${waitText(t.estimatedWaitMinutes, t.position)}",
                    fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Ink
                )
            }
            "serving" -> Text("It's your turn. Please go to the counter.", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
            "done" -> Text("Your turn is finished.", fontSize = 16.sp, color = Ink)
            else -> Text("You left this queue.", fontSize = 16.sp, color = Ink)
        }
        Spacer(Modifier.height(16.dp))
        Stat("Now serving", t.nowServing ?: "—")
        t.position?.let { Stat("Your position", "#$it") }
    }
    Spacer(Modifier.height(20.dp))
    if (t.status == "waiting") {
        OutlinedButton(
            onClick = onCancel,
            enabled = !isCancelling,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(if (isCancelling) "Cancelling..." else "Cancel token")
        }
    } else if (t.status == "done" || t.status == "cancelled") {
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Back to queue") }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 15.sp)
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(20.dp)
    ) { Column { content() } }
}

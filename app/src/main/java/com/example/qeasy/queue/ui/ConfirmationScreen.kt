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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.qeasy.designsystem.StatusPill
import com.example.qeasy.queue.domain.QueueProgress
import com.example.qeasy.queue.model.Channel
import com.example.qeasy.queue.model.TokenStatus
import com.example.qeasy.queue.model.tokenLabel
import kotlinx.coroutines.delay

/**
 * Queue confirmation. The proposal has no hi-fi for this step, so it reuses the hi-fi "Live queue"
 * screen: blue token card, queue progress and "What happens next?". Cancel token is not included
 * (that is a separate requirement, FR09).
 */
@Composable
fun ConfirmationScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConfirmationViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val progress = state.progress

    // The first snapshot can arrive before our new token does; only complain after a few seconds.
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(progress == null) {
        timedOut = false
        if (progress == null) {
            delay(5_000)
            timedOut = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        ScreenTopBar(title = "Queue confirmation", onBack = onDone)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            when {
                state.error != null -> MessageCard(state.error.orEmpty())
                progress != null -> TokenContent(state.serviceName, progress, state.alreadyHadToken)
                timedOut -> MessageCard("We couldn't find your token for today. Go back and try joining again.")
                else -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        Box(Modifier.padding(20.dp)) { PrimaryButton("Done", onClick = onDone) }
    }
}

@Composable
private fun TokenContent(serviceName: String, progress: QueueProgress, alreadyHadToken: Boolean) {
    val token = progress.myToken

    if (alreadyHadToken) {
        MessageCard("You already had a token for today, so we kept it.", isError = false)
        Spacer(Modifier.height(12.dp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            serviceName.ifBlank { "Your queue" },
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = QColors.Navy,
            modifier = Modifier.weight(1f),
        )
        StatusPill(
            text = when (token.status) {
                TokenStatus.WAITING -> "Waiting"
                TokenStatus.CALLED -> "Your turn"
                TokenStatus.SERVED -> "Served"
                TokenStatus.SKIPPED -> "Skipped"
            },
            positive = token.status == TokenStatus.WAITING || token.status == TokenStatus.CALLED,
        )
    }
    Spacer(Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(QColors.Primary)
            .padding(20.dp),
    ) {
        Text("YOUR TOKEN", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(tokenLabel(token.number), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
        Text(
            when (token.status) {
                TokenStatus.WAITING -> when (progress.peopleAhead) {
                    0 -> "You're next"
                    1 -> "1 person ahead"
                    else -> "${progress.peopleAhead} people ahead"
                }
                TokenStatus.CALLED -> "It's your turn. Please go to the counter."
                TokenStatus.SERVED -> "You've been served."
                TokenStatus.SKIPPED -> "Your turn was skipped. Ask staff if you are still here."
            },
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (token.status == TokenStatus.WAITING) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (progress.etaMinutes == 0) "Your turn is coming up" else "Estimated turn in ${progress.etaMinutes} minutes",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when (token.channel) {
                Channel.REMOTE -> "Joined remotely"
                Channel.QR -> "Joined by QR check-in"
                Channel.PHYSICAL -> "Walk-in token"
            },
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 12.sp,
        )
    }

    Spacer(Modifier.height(24.dp))
    Text("Queue progress", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = QColors.Navy)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            progress.nowServing?.let { "Now serving ${tokenLabel(it.number)}" } ?: "Nobody called yet",
            color = QColors.Navy,
            fontSize = 14.sp,
        )
        Text(tokenLabel(token.number), color = QColors.Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
    Spacer(Modifier.height(8.dp))
    LinearProgressIndicator(
        progress = { progress.fraction },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = QColors.Primary,
        trackColor = QColors.Outline,
    )

    Spacer(Modifier.height(24.dp))
    Text("What happens next?", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = QColors.Navy)
    Spacer(Modifier.height(8.dp))
    Text("Keep this screen open to follow your place live.", color = QColors.Muted, fontSize = 14.sp)
    Text("Arrive when your number is called.", color = QColors.Muted, fontSize = 14.sp)
    Text("If you miss your call, staff may move your token back.", color = QColors.Muted, fontSize = 14.sp)
}

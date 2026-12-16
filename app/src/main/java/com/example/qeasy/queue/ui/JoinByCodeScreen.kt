package com.example.qeasy.queue.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qeasy.designsystem.MessageCard
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.SecondaryButton
import com.example.qeasy.queue.domain.JoinResult

/** Shown briefly after a QR scan / manual code: joins the queue, then moves on or explains what went wrong. */
@Composable
fun JoinByCodeScreen(
    onJoined: (JoinResult) -> Unit,
    onBack: () -> Unit,
    onNeedLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JoinByCodeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        val s = state
        if (s is JoinState.Joined) onJoined(s.result)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val s = state) {
            is JoinState.Failed -> {
                Text("We couldn't join the queue", fontSize = 20.sp, color = QColors.Navy)
                Spacer(Modifier.height(12.dp))
                MessageCard(s.message)
                Spacer(Modifier.height(20.dp))
                if (s.needsLogin) {
                    PrimaryButton("Create account", onClick = onNeedLogin)
                } else {
                    PrimaryButton("Try again", onClick = viewModel::join)
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton("Back", onClick = onBack)
            }
            else -> {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Joining the queue...", color = QColors.Muted)
            }
        }
    }
}

package com.example.qeasy.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.ScreenTopBar

/**
 * Temporary stand-in. Login is a teammate's feature, so it is not built here.
 * When their login screen is merged, replace this composable in AppNavigation (Routes.LOGIN).
 */
@Composable
fun LoginPlaceholderScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        ScreenTopBar(title = "Log in", onBack = onBack)
        Column(Modifier.padding(20.dp)) {
            Text("The login screen is built by another team member and is not part of this branch yet.", color = QColors.Muted)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Back", onClick = onBack)
        }
    }
}

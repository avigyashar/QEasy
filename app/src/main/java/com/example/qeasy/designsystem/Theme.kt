package com.example.qeasy.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colours taken from the high-fidelity prototype (blue primary, navy text, soft grey-blue surfaces). */
object QColors {
    val Primary = Color(0xFF3B82F6)
    val Navy = Color(0xFF1B2B48)
    val NavyCard = Color(0xFF1F3550)
    val Muted = Color(0xFF64748B)
    val Background = Color(0xFFF7F9FC)
    val Outline = Color(0xFFE2E8F0)
    val Tint = Color(0xFFE8F0FC)
    val TintText = Color(0xFF1E4FA3)
    val Danger = Color(0xFFB42318)
    val DangerTint = Color(0xFFFDECEA)
    val Success = Color(0xFF1E7B3A)
    val SuccessTint = Color(0xFFE6F4EA)
}

private val LightScheme = lightColorScheme(
    primary = QColors.Primary,
    onPrimary = Color.White,
    primaryContainer = QColors.Tint,
    onPrimaryContainer = QColors.TintText,
    secondary = QColors.Navy,
    onSecondary = Color.White,
    background = QColors.Background,
    onBackground = QColors.Navy,
    surface = Color.White,
    onSurface = QColors.Navy,
    surfaceVariant = QColors.Tint,
    onSurfaceVariant = QColors.Muted,
    outline = QColors.Outline,
    error = QColors.Danger,
    onError = Color.White,
)

@Composable
fun QEasyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = Typography(),
        content = content,
    )
}

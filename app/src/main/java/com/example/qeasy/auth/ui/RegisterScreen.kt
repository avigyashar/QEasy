package com.example.qeasy.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qeasy.designsystem.MessageCard
import com.example.qeasy.designsystem.PrimaryButton
import com.example.qeasy.designsystem.QColors
import com.example.qeasy.designsystem.QTextField
import com.example.qeasy.designsystem.SecondaryButton

/**
 * "Create account" screen. Layout and colours follow the hi-fi prototype.
 *
 * Deviation from the prototype (needs team confirmation): the prototype asks for a mobile number,
 * but the required stack is Firebase email/password and users/{uid} stores an email, so this screen
 * asks for Full name, Email address and Password instead (the low-fi field set).
 */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onLogIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
    notice: String? = null,
    viewModel: RegisterViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.registered) {
        if (state.registered) onRegistered()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QColors.Background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            Text("Create account", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = QColors.Navy)
            Spacer(Modifier.height(6.dp))
            Text("Get updates for your queue, in one place.", fontSize = 15.sp, color = QColors.Muted)

            if (notice != null) {
                Spacer(Modifier.height(16.dp))
                MessageCard(notice, isError = false)
            }

            Spacer(Modifier.height(28.dp))
            QTextField(
                label = "Full name",
                value = state.name,
                onValueChange = viewModel::onNameChange,
                placeholder = "Your name",
                error = state.errors.name,
                enabled = !state.loading,
            )
            Spacer(Modifier.height(16.dp))
            QTextField(
                label = "Email address",
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "name@example.com",
                error = state.errors.email,
                keyboardType = KeyboardType.Email,
                enabled = !state.loading,
            )
            Spacer(Modifier.height(16.dp))
            QTextField(
                label = "Password",
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                placeholder = "At least 8 characters",
                error = state.errors.password,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                imeAction = ImeAction.Done,
                onImeDone = viewModel::submit,
                enabled = !state.loading,
            )

            if (state.formError != null) {
                Spacer(Modifier.height(16.dp))
                MessageCard(state.formError.orEmpty())
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = "Create account",
                onClick = viewModel::submit,
                loading = state.loading,
            )

            Spacer(Modifier.height(16.dp))
            Text(
                "or continue with",
                color = QColors.Muted,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                text = "Continue as guest",
                onClick = onContinueAsGuest,
                enabled = !state.loading,
            )

            Spacer(Modifier.height(32.dp))
            TextButton(
                onClick = onLogIn,
                enabled = !state.loading,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth(),
            ) {
                Text("Have an account? Log in", color = QColors.Primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

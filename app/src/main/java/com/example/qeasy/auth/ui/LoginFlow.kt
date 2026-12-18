package com.example.qeasy.auth.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Sprint 3 + 4: the Log in screen (mobile number + SMS code) and "Forgot password" (email code).
 * The two view models are created by the caller (MainActivity: `by viewModels()`).
 * [onLoggedIn] is called once, after a successful login.
 */
@Composable
fun LoginFlow(login: PhoneLoginViewModel, reset: PasswordResetViewModel, onLoggedIn: () -> Unit) {
    val activity = LocalActivity.current
    var inForgotPassword by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(login.loggedIn) {
        if (login.loggedIn) onLoggedIn()
    }

    if (inForgotPassword) {
        ForgotPasswordFlow(
            reset = reset,
            onExit = {
                reset.start()
                inForgotPassword = false
            }
        )
    } else {
        when (login.screen) {
            LoginStep.Login -> LoginBody(
                isLoading = login.isLoading,
                error = login.error,
                onSendOtpClick = { number -> activity?.let { login.sendCode(it, number) } },
                onForgotPasswordClick = {
                    reset.start()
                    inForgotPassword = true
                }
            )

            LoginStep.Otp -> {
                BackHandler { login.backToLogin() }
                OTPBody(
                    sentTo = login.phoneNumber,
                    isLoading = login.isLoading,
                    error = login.error,
                    resendKey = login.codeSentCount,
                    onVerifyClick = { code -> login.verifyCode(code) },
                    onResendClick = { activity?.let { login.resendCode(it) } },
                    onBackClick = { login.backToLogin() }
                )
            }
        }
    }
}

// The three steps of "Forgot password": email, code from the email, new password.
@Composable
fun ForgotPasswordFlow(reset: PasswordResetViewModel, onExit: () -> Unit) {
    BackHandler { if (!reset.back()) onExit() }

    when (reset.step) {
        ResetStep.Email -> ForgetPasswordBody(
            isLoading = reset.isLoading,
            error = reset.error,
            onSendCodeClick = { email -> reset.sendCode(email) },
            onBackToLoginClick = onExit
        )

        ResetStep.Code -> OTPBody(
            sentTo = reset.email,
            title = "Check your email",
            resendSeconds = 60,
            isLoading = reset.isLoading,
            error = reset.error,
            resendKey = reset.codeSentCount,
            onVerifyClick = { code -> reset.verifyCode(code) },
            onResendClick = { reset.resendCode() },
            onBackClick = { reset.back() }
        )

        ResetStep.NewPassword -> NewPasswordBody(
            isLoading = reset.isLoading,
            error = reset.error,
            onSaveClick = { password, confirm -> reset.resetPassword(password, confirm) },
            onBackClick = { reset.back() }
        )

        ResetStep.Done -> PasswordChangedBody(onBackToLoginClick = onExit)
    }
}
